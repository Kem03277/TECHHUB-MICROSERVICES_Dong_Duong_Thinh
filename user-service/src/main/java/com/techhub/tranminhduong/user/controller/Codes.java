package com.techhub.tranminhduong.user.controller;

import com.github.benmanes.caffeine.cache.*;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.*;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Component
class Codes {
    enum Purpose { SIGNUP, RESET }
    private record Code(String digits, AtomicInteger attempts) {}
    private final SecureRandom random = new SecureRandom();
    private final Cache<String,Code> codes = cache(300);
    private final Cache<String,AtomicInteger> limits = cache(60);
    private final MailSender sender;
    private final String from;

    private static <V> Cache<String,V> cache(int seconds) {
        return Caffeine.newBuilder().maximumSize(20000).expireAfterWrite(Duration.ofSeconds(seconds)).build();
    }

    Codes(org.springframework.mail.javamail.JavaMailSender mail, @Value("${app.from}") String from) {
        this.sender = mail;
        this.from = from;
    }

    void limit(String key, int max) {
        if (limits.get(key, k -> new AtomicInteger()).incrementAndGet() > max)
            throw new ResponseStatusException(TOO_MANY_REQUESTS);
    }

    void send(String email, Purpose purpose, String ip) {
        limit("send-ip:"+ip, 20);
        limit("send:"+email, 1);
        var code = new Code(String.format(Locale.ROOT,"%06d",random.nextInt(1000000)), new AtomicInteger());
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("TechHub - "+purpose);
        message.setText("OTP "+purpose+": "+code.digits()+" (5 phút). Không chia sẻ mã này.");
        String key = purpose+":"+email;
        codes.put(key,code);
        try { sender.send(message); }
        catch (MailException ex) {
            codes.asMap().remove(key,code);
            throw new ResponseStatusException(SERVICE_UNAVAILABLE);
        }
    }

    void consume(String email, Purpose purpose, String digits) {
        String key = purpose+":"+email;
        var code = codes.getIfPresent(key);
        if (code != null) {
            synchronized (code) {
                if (code.digits().equals(digits) && codes.asMap().remove(key,code)) return;
                if (code.attempts().incrementAndGet() >= 5) codes.asMap().remove(key,code);
            }
        }
        throw new ResponseStatusException(BAD_REQUEST,"OTP không hợp lệ");
    }

    void cancelReset(String email) { codes.invalidate(Purpose.RESET+":"+email); }
}
