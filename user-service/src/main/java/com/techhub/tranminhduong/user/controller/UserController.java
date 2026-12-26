package com.techhub.tranminhduong.user.controller;

import com.techhub.tranminhduong.user.entity.User;
import com.techhub.tranminhduong.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;
    private final Codes codes;
    private final String dummy;

    public UserController(UserRepository users, PasswordEncoder passwords, JwtEncoder tokens, Codes codes) {
        this.users=users;
        this.passwords=passwords;
        this.tokens=tokens;
        this.codes=codes;
        this.dummy=passwords.encode(UUID.randomUUID().toString());
    }

    record View(Long id, String fullName, String email, String phone, String role, boolean locked) {
        static View of(User u) {
            return new View(u.getId(),u.getFullName(),u.getEmail(),u.getPhone(),u.isAdmin()?"ADMIN":"USER",u.isLocked());
        }
    }
    record Otp(@NotBlank @Email @Size(max=150) String email, @NotNull Codes.Purpose purpose) {}
    record Signup(@NotBlank @Size(max=150) String fullName, @NotBlank @Email @Size(max=150) String email,
                  @Pattern(regexp="[+0-9 -]{7,30}") String phone, @NotBlank @Size(min=12,max=128) String password,
                  @NotNull @Pattern(regexp="[0-9]{6}") String otp) {}
    record Login(@NotBlank @Email @Size(max=150) String email, @NotBlank @Size(max=128) String password) {}
    record Reset(@NotBlank @Email @Size(max=150) String email, @NotNull @Pattern(regexp="[0-9]{6}") String otp,
                 @NotBlank @Size(min=12,max=128) String newPassword) {}
    record Change(@NotBlank @Size(max=128) String currentPassword, @NotBlank @Size(min=12,max=128) String newPassword) {}
    record Profile(@NotBlank @Size(max=150) String fullName, @Pattern(regexp="[+0-9 -]{7,30}") String phone) {}
    record Lock(@NotNull Boolean locked) {}
    record Results(List<View> content,int page,int size,long totalElements,int totalPages) {}

    private String normalize(String email) { if (!email.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+")) throw new ResponseStatusException(BAD_REQUEST); return email.toLowerCase(Locale.ROOT); }
    private Long id(Principal p) { return Long.valueOf(p.getName()); }
    private User editable(Long id) {
        return users.findForUpdateById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @PostMapping("/otp") @ResponseStatus(ACCEPTED)
    public void otp(@Valid @RequestBody Otp body, HttpServletRequest request) {
        codes.send(normalize(body.email()),body.purpose(),request.getRemoteAddr());
    }

    @PostMapping("/signup") @ResponseStatus(CREATED)
    public View signup(@Valid @RequestBody Signup body) {
        String email=normalize(body.email());
        codes.consume(email,Codes.Purpose.SIGNUP,body.otp());
        var user=new User(body.fullName().strip(),email,body.phone());
        user.changePassword(passwords.encode(body.password()));
        try { return View.of(users.saveAndFlush(user)); }
        catch (DataIntegrityViolationException ex) { throw new ResponseStatusException(CONFLICT); }
    }

    @PostMapping("/signin")
    public Map<String,Object> signin(@Valid @RequestBody Login body,HttpServletRequest request) {
        String email=normalize(body.email());
        codes.limit("login-ip:"+request.getRemoteAddr(),60);
        codes.limit("login:"+email,10);
        var u=users.findByEmail(email).orElse(null);
        String hash=u==null?null:u.passwordHash();
        if (!passwords.matches(body.password(),hash==null?dummy:hash) || hash==null || u.isLocked())
            throw new ResponseStatusException(UNAUTHORIZED);
        var now=Instant.now();
        var claims=JwtClaimsSet.builder().issuer("techhub-user").subject(u.getId().toString())
            .issuedAt(now).expiresAt(now.plusSeconds(900)).id(UUID.randomUUID().toString())
            .claim("ver",u.version()).build();
        var header=JwsHeader.with(MacAlgorithm.HS256).build();
        String jwt=tokens.encode(JwtEncoderParameters.from(header,claims)).getTokenValue();
        return Map.of("accessToken",jwt,"tokenType","Bearer","expiresIn",900,"user",View.of(u));
    }

    @PostMapping("/logout") @Transactional @ResponseStatus(NO_CONTENT)
    public void logout(Principal p) { editable(id(p)).revoke(); }

    @GetMapping("/profile")
    public View profile(Principal p) { return View.of(users.findById(id(p)).orElseThrow()); }

    @PutMapping("/profile") @Transactional
    public View update(Principal p,@Valid @RequestBody Profile body) {
        var u=editable(id(p));
        u.setFullName(body.fullName().strip());
        u.setPhone(body.phone());
        return View.of(u);
    }

    @PostMapping("/change-password") @Transactional @ResponseStatus(NO_CONTENT)
    public void change(Principal p,@Valid @RequestBody Change body) {
        codes.limit("change:"+id(p),5);
        var u=editable(id(p));
        if (!passwords.matches(body.currentPassword(),u.passwordHash())) throw new ResponseStatusException(FORBIDDEN);
        codes.cancelReset(u.getEmail());
        u.changePassword(passwords.encode(body.newPassword()));
    }

    @PostMapping("/reset-password") @Transactional @ResponseStatus(NO_CONTENT)
    public void reset(@Valid @RequestBody Reset body) {
        String email=normalize(body.email());
        codes.consume(email,Codes.Purpose.RESET,body.otp());
        users.findByEmail(email).filter(u -> u.getEmail().equals(email) && u.passwordHash()!=null && !u.isLocked())
            .ifPresent(u -> editable(u.getId()).changePassword(passwords.encode(body.newPassword())));
    }

    @GetMapping
    public Results list(@RequestParam(defaultValue="") @Size(max=150) String q,
                        @RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,
                        @RequestParam(defaultValue="10") @Min(1) @Max(100) int size) {
        var pageable=PageRequest.of(page,size,Sort.by("id"));
        String term=q.strip();
        var result=term.isEmpty()?users.findAll(pageable):
            users.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContaining(term,term,term,pageable);
        return new Results(result.map(View::of).getContent(),page,size,result.getTotalElements(),result.getTotalPages());
    }

    @GetMapping("/{id}")
    public View detail(@PathVariable Long id,Principal p) {
        if (!id.equals(id(p)) && !users.findById(id(p)).orElseThrow().isAdmin())
            throw new ResponseStatusException(FORBIDDEN);
        return View.of(users.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND)));
    }

    @PatchMapping("/{id}/lock") @Transactional
    public View lock(@PathVariable Long id,@Valid @RequestBody Lock body) {
        var u=editable(id);
        if (u.isAdmin()) throw new ResponseStatusException(FORBIDDEN);
        u.lock(body.locked());
        return View.of(u);
    }
}
