package com.misistemavendemas.clases.skydropx.ship;

/**
 *
 * @author UsuarioSG
 */
public class IncludedItem {
    private String id;
    private String type;
    private IncludedAttributes attributes; // Usa la interfaz/clase base para atributos
    private IncludedRelationships relationships;

    // Getters y Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public IncludedAttributes getAttributes() {
        return attributes;
    }

    public void setAttributes(IncludedAttributes attributes) {
        this.attributes = attributes;
    }

    public IncludedRelationships getRelationships() {
        return relationships;
    }

    public void setRelationships(IncludedRelationships relationships) {
        this.relationships = relationships;
    }
}
