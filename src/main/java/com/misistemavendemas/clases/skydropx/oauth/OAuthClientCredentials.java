package com.misistemavendemas.clases.skydropx.oauth;

/**
 *
 * @author AtahualpaCreativo
 */
public class OAuthClientCredentials {
    private String client_id;
    private String client_secret;
    private String grant_type;
    private String redirect_uri;
    private String refresh_token;
    private String scope;

    // Constructor vacío (necesario para algunas bibliotecas como Jackson)
    public OAuthClientCredentials() {
    }

    // Constructor con todos los campos
    public OAuthClientCredentials(String clientId, String clientSecret, String grantType, String redirectUri, String refreshToken, String scope) {
        this.client_id = clientId;
        this.client_secret = clientSecret;
        this.grant_type = grantType;
        this.redirect_uri = redirectUri;
        this.refresh_token = refreshToken;
        this.scope = scope;
    }

    // Getters y Setters
    public String getClient_id() {
        return client_id;
    }

    public void setClient_id(String clientId) {
        this.client_id = clientId;
    }

    public String getClient_secret() {
        return client_secret;
    }

    public void setClient_secret(String clientSecret) {
        this.client_secret = clientSecret;
    }

    public String getGrant_type() {
        return grant_type;
    }

    public void setGrant_type(String grantType) {
        this.grant_type = grantType;
    }

    public String getRedirect_uri() {
        return redirect_uri;
    }

    public void setRedirect_uri(String redirectUri) {
        this.redirect_uri = redirectUri;
    }

    public String getRefresh_token() {
        return refresh_token;
    }

    public void setRefresh_token(String refreshToken) {
        this.refresh_token = refreshToken;
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }
}