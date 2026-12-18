package com.misistemavendemas.clases.mercadopago;

import com.google.gson.annotations.SerializedName;

public class PointConfig {

    @SerializedName("terminal_id")
    private String terminalId;

    @SerializedName("print_on_terminal")
    private String printOnTerminal = "no_ticket";

    public PointConfig() {
    }

    public PointConfig(String terminalId) {
        this.terminalId = terminalId;
    }

    public String getTerminalId() { return terminalId; }
    public void setTerminalId(String terminalId) { this.terminalId = terminalId; }

    public String getPrintOnTerminal() { return printOnTerminal; }
    public void setPrintOnTerminal(String printOnTerminal) { this.printOnTerminal = printOnTerminal; }
}