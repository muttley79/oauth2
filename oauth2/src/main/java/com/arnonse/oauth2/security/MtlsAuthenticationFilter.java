package com.arnonse.oauth2.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.cert.X509Certificate;
import java.util.List;

public class MtlsAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(MtlsAuthenticationFilter.class);
    private static final String CERT_ATTR = "jakarta.servlet.request.X509Certificate";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        X509Certificate[] certs = (X509Certificate[]) request.getAttribute(CERT_ATTR);

        if (certs == null || certs.length == 0) {
            log.debug("No client certificate presented for {}", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"invalid_client\",\"error_description\":\"Client certificate required\"}");
            return;
        }

        X509Certificate clientCert = certs[0];
        String fingerprint = CertificateUtils.computeSha256Fingerprint(clientCert);
        log.debug("Client certificate fingerprint: {}", fingerprint);

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                fingerprint, clientCert, List.of(new SimpleGrantedAuthority("ROLE_OAUTH_CLIENT")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        filterChain.doFilter(request, response);
    }
}
