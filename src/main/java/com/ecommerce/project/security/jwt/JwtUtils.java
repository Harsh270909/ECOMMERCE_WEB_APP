package com.ecommerce.project.security.jwt;

import com.ecommerce.project.security.services.UserDetailsImpl;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtils {

    private static final Logger logger= LoggerFactory.getLogger("JwtUtils");

    @Value("${spring.app.jwtExpirationMs}")
    private int jwtExpirationMs;

    @Value("${spring.app.jwtSecret}")
    private String jwtSecret;

    @Value("${spring.ecom.app.jwtCookie}")
    private String jwtCookie;



    // Getting JWT From Header
    // in this we did the job of extracting or getting the token from the header if it sent to us

//    public String getJwtFromHeader(HttpServletRequest request)
//    {
//        String brearerToken = request.getHeader("Authorization");
//        logger.debug("Authorization Header : {}",brearerToken);
//
//        if(brearerToken!=null && brearerToken.startsWith("Bearer "))
//        {
//            return brearerToken.substring(7);  // Remove Bearer Prefix
//        }
//        return null;
//    }

    //for cookies

    public String getJwtFromCookies(HttpServletRequest request)
    {
        Cookie cookie= WebUtils.getCookie(request,jwtCookie);
        if(cookie!=null)
        {
            return cookie.getValue();
        }
        else
        {
            return null;
        }
    }

    public String getJwtFromHeader(HttpServletRequest request)
    {
        String bearerToken=request.getHeader("Authorization");

        if(bearerToken!= null && bearerToken.startsWith("Bearer "))
        {
            return bearerToken.substring(7);
        }
        return null;
    }

    public ResponseCookie generateJwtCookie(UserDetailsImpl userPrinciple)
    {
        String jwt=generateTokenFromUsername(userPrinciple.getUsername());
        ResponseCookie cookie=ResponseCookie.from(jwtCookie,jwt)
                .path("/")
                .maxAge(24 * 60 * 60)
                .httpOnly(false)
                .secure(true)
                .sameSite("None")
                .build();

        return cookie;
    }

    public ResponseCookie getCleanJwtCookie() {
        return ResponseCookie.from(jwtCookie, "")
                .path("/")
                .maxAge(0)
                .secure(true)
                .sameSite("None")
                .build();
    }





    public String generateTokenFromUsername(String username)
    {


        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date((new Date().getTime()+jwtExpirationMs)))
                .signWith(Key())
                .compact();

    }

    // Generating Token from Username

//    public String generateTokenFromUsername(UserDetails userDetails)
//    {
//        String username=userDetails.getUsername();
//
//        return Jwts.builder()
//                .subject(username)
//                .issuedAt(new Date())
//                .expiration(new Date((new Date().getTime()+jwtExpirationMs)))
//                .signWith(Key())
//                .compact();
//
//    }



    // Generating Username from JWT Token

    public String getUserNameFromJWTToken(String token)
    {
        return Jwts.parser()
                .verifyWith((SecretKey) Key())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }
    // Generating Signing Key

    public Key Key()
    {
        return Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(jwtSecret)
        );
    }
    // Validation JWT Token

    public boolean validateJwtToken(String authToken)
    {
        try {
            System.out.println("Validate");
            Jwts.parser()
                    .verifyWith((SecretKey) Key())
                    .build()
                    .parseSignedClaims(authToken);

            return true;
        }

        catch (MalformedJwtException exception)
        {
            logger.error("Invalid JWT token :{}",exception.getMessage());
        }
        catch (ExpiredJwtException exception)
        {
            logger.error("JWT token is expired :{}",exception.getMessage());
        }
        catch (UnsupportedJwtException exception)
        {
            logger.error("JWT token is unsupported :{}",exception.getMessage());
        }
        catch (IllegalArgumentException exception)
        {
            logger.error("JWT claims string is empty :{}",exception.getMessage());
        }

        return false;
    }
}