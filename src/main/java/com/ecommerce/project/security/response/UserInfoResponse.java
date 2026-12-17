package com.ecommerce.project.security.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.ResponseCookie;

import java.util.List;


@Data
@NoArgsConstructor
public class UserInfoResponse {

    private Long id;


    private String jwtToken;

    private String username;

    private List<String> roles;

    private String email;

    @JsonIgnore
    private ResponseCookie jwtCookie;




    public UserInfoResponse(Long id,String jwtToken, String username, List<String> roles) {
        this.id=id;
        this.jwtToken = jwtToken;
        this.username = username;
        this.roles = roles;
    }

    public UserInfoResponse(Long id, String username,List<String> roles,String email) {
        this.id=id;
        this.username = username;
        this.roles = roles;
        this.email=email;
    }


    public UserInfoResponse(Long id, String username,List<String> roles) {
        this.id=id;
        this.username = username;
        this.roles = roles;
    }

    public UserInfoResponse(Long id, String jwtToken, String username,
                            List<String> roles, String email, ResponseCookie jwtCookie) {
        this.id = id;
        this.jwtToken = jwtToken;
        this.username = username;
        this.roles = roles;
        this.email = email;
        this.jwtCookie = jwtCookie;
    }



    public void setJwtToken(String jwtToken) {
        this.jwtToken = jwtToken;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @JsonIgnore
    public ResponseCookie getJwtCookie() {
        return jwtCookie;
    }

    public void setJwtCookie(ResponseCookie jwtCookie) {
        this.jwtCookie = jwtCookie;
    }
}