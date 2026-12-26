package com.techhub.tranminhduong.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class UserServiceApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper mapper;
    @MockBean JavaMailSender mail;
    String base="/api/users";
    String password="test-password-123";

    ResultActions call(MockHttpServletRequestBuilder r,String token,String body,int expected) throws Exception {
        if (token!=null) r.header("Authorization","Bearer "+token);
        return mvc.perform(r.contentType("application/json").content(body)).andExpect(status().is(expected));
    }

    String otp(String email,String purpose) throws Exception {
        clearInvocations(mail);
        call(post(base+"/otp"),null,"{\"email\":\""+email+"\",\"purpose\":\""+purpose+"\"}",202);
        var msg=ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(msg.capture());
        return msg.getValue().getText().split(": ")[1].substring(0,6);
    }

    String login(String email,String pass) throws Exception {
        var result=call(post(base+"/signin"),null,"{\"email\":\""+email+"\",\"password\":\""+pass+"\"}",200);
        return mapper.readTree(result.andReturn().getResponse().getContentAsString()).get("accessToken").asText();
    }

    String signup(String email) throws Exception {
        String code=otp(email,"SIGNUP");
        String data="""
            {"fullName":"Test","email":"%s","password":"%s","otp":"%s"}
            """.formatted(email,password,code);
        call(post(base+"/signup"),null,data,201).andExpect(jsonPath("$.role").value("USER"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
        call(post(base+"/signup"),null,data,400);
        return login(email,password);
    }

    @Test void lifecycle() throws Exception {
        String email="user@example.org";
        String user=signup(email);
        String admin=signup("admin@example.org");
        db.update("update users set admin=true where email='admin@example.org'");
        Long id=db.queryForObject("select id from users where email=?",Long.class,email);
        call(get(base),null,"",401);
        call(get(base),user,"",403);
        call(get(base+"/1"),user,"",403);
        call(get(base+"/profile"),user+"bad","",401);
        call(put(base+"/profile"),user,"{\"fullName\":\"Updated\"}",200);
        call(get(base+"?q=Updated&page=0&size=1"),admin,"",200).andExpect(jsonPath("$.totalElements").value(1));
        call(get(base+"?size=101"),admin,"",400);
        String path=base+"/"+id+"/lock";
        call(patch(path),user,"{\"locked\":true}",403);
        call(patch(path),admin,"{\"locked\":true}",200);
        call(post(base+"/signin"),null,"{\"email\":\"user@example.org\",\"password\":\"test-password-123\"}",401);
        call(get(base+"/profile"),user,"",401);
        call(patch(path),admin,"{\"locked\":false}",200);
        call(get(base+"/profile"),user,"",401);
        user=login(email,password);
        call(post(base+"/change-password"),user,"{\"currentPassword\":\"test-password-123\",\"newPassword\":\"new-password-123\"}",204);
        call(get(base+"/profile"),user,"",401);
        user=login(email,"new-password-123");
        call(post(base+"/logout"),user,"",204);
        call(get(base+"/profile"),user,"",401);
    }

    @Test void reset() throws Exception {
        String code=otp("reset@example.org","RESET");
        db.update("insert into users(full_name,email,password_hash) values('Reset','reset@example.org','existing')");
        String data="{\"email\":\"reset@example.org\",\"otp\":\""+code+"\",\"newPassword\":\""+password+"\"}";
        call(post(base+"/reset-password"),null,data,204);
        call(post(base+"/reset-password"),null,data,400);
        login("reset@example.org",password);
    }
}
