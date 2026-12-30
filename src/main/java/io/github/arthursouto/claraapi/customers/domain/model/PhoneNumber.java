package io.github.arthursouto.claraapi.customers.domain.model;

/**
 * A phone as it is compared between what was registered and what a channel says. Brazilian numbers ignore the
 * ninth digit of mobiles, which WhatsApp often leaves out of the {@code wa_id}, and may come without the 55.
 */
public record PhoneNumber(String key) {

    private static final String BRAZIL = "55";

    public static PhoneNumber of(String text) {
        String digits = text == null ? "" : text.replaceAll("\\D", "").replaceFirst("^0+", "");
        // Area code and number, with or without the ninth digit.
        if (digits.length() == 10 || digits.length() == 11) {
            digits = BRAZIL + digits;
        }
        if (digits.startsWith(BRAZIL) && digits.length() == 13 && digits.charAt(4) == '9') {
            digits = digits.substring(0, 4) + digits.substring(5);
        }
        return new PhoneNumber(digits);
    }

    /** The digits every way of writing this number ends with. */
    public String ending() {
        return key.substring(Math.max(0, key.length() - 8));
    }
}
