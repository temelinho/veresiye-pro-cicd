package com.veresiyepro.web;

import java.io.Serializable;

/** Yönlendirme (Post/Redirect/Get) sonrası bir kez gösterilecek mesaj. */
public class Flash implements Serializable {

    private final String type;
    private final String message;

    public Flash(String type, String message) {
        this.type = type;
        this.message = message;
    }

    public String getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }
}
