package com.arnonse.oauth2.config;

import javax.net.SocketFactory;
import javax.net.ssl.SSLSocketFactory;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;

/**
 * JNDI-compatible SSLSocketFactory for LDAPS with a custom CA certificate.
 * JNDI calls the static {@code getDefault()} method via reflection.
 */
public class LdapSslSocketFactory extends SSLSocketFactory {

    private static SSLSocketFactory delegate;

    public static synchronized void setDelegate(SSLSocketFactory factory) {
        delegate = factory;
    }

    public static synchronized SocketFactory getDefault() {
        if (delegate == null) {
            return SSLSocketFactory.getDefault();
        }
        return new LdapSslSocketFactory();
    }

    private SSLSocketFactory delegate() {
        return delegate != null ? delegate : (SSLSocketFactory) SSLSocketFactory.getDefault();
    }

    @Override
    public String[] getDefaultCipherSuites() {
        return delegate().getDefaultCipherSuites();
    }

    @Override
    public String[] getSupportedCipherSuites() {
        return delegate().getSupportedCipherSuites();
    }

    @Override
    public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
        return delegate().createSocket(s, host, port, autoClose);
    }

    @Override
    public Socket createSocket(String host, int port) throws IOException {
        return delegate().createSocket(host, port);
    }

    @Override
    public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
        return delegate().createSocket(host, port, localHost, localPort);
    }

    @Override
    public Socket createSocket(InetAddress host, int port) throws IOException {
        return delegate().createSocket(host, port);
    }

    @Override
    public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
        return delegate().createSocket(address, port, localAddress, localPort);
    }
}
