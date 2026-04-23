package br.com.zenon.fraud;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

public class MessageResolver {
    private static ResourceBundle messagesBundle;

    static {
        try {
            Locale locale = Locale.of("pt", "BR");

            messagesBundle = ResourceBundle.getBundle("messages_pt_BR", locale);
        } catch (Exception e) {
            messagesBundle = ResourceBundle.getBundle("messages_en_US");
        }
    }

    private MessageResolver() {
    }

    public static String getMessage(String key, Object... params) {
        try {
            String message = messagesBundle.getString(key);

            if (params.length > 0) {
                return MessageFormat.format(message, params);
            }

            return message;
        } catch (Exception e) {
            return key;
        }
    }

    public static void setLocale(String language, String country) {
        try {
            Locale locale = Locale.of(language, country);

            String bundleName = "messages_" + language.toUpperCase() + "_" + country.toUpperCase();

            messagesBundle = ResourceBundle.getBundle(bundleName, locale);
        } catch (Exception e) {
            System.err.println("Erro ao carregar locale: " + language + "_" + country);
        }
    }
}

