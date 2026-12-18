package com.misistemavendemas.clases;

public class ApiClass {

    private String apikey;
    private AmxPrintConf conf;

    public AmxPrintConf getConf() {
        return conf;
    }

    public void setConf(AmxPrintConf conf) {
        this.conf = conf;
    }

    public String getApikey() {
        return apikey;
    }

    public void setApikey(String apikey) {
        this.apikey = apikey;
    }
}
