package com.misistemavendemas.clases.countries;

/**
 *
 * @author AtahualpaCreativo
 */
public class Countries {
    public Flags flags;
    public Name name;
    public Idd idd;
    public Translations translations;

    public Flags getFlags() {
        return flags;
    }

    public void setFlags(Flags flags) {
        this.flags = flags;
    }

    public Name getName() {
        return name;
    }

    public void setName(Name name) {
        this.name = name;
    }

    public Idd getIdd() {
        return idd;
    }

    public void setIdd(Idd idd) {
        this.idd = idd;
    }

    public Translations getTranslations() {
        return translations;
    }

    public void setTranslations(Translations translations) {
        this.translations = translations;
    }    
}