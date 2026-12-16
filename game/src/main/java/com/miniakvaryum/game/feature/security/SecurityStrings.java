package com.miniakvaryum.game.feature.security;

import java.util.List;

/** User-visible texts of the parent gate. */
final class SecurityStrings {

    static final String PARENTS_BUTTON = "Parents";
    static final String GATE_TITLE = "Parent area";
    static final String SET_PIN = "Set a PIN";
    static final String REPEAT_PIN = "Enter the same PIN again";
    static final String ENTER_PIN = "Enter PIN";
    static final String PINS_DIFFERENT = "The two PINs are different. Try again.";
    /** Use with String.format: number of digits of a PIN. */
    static final String WRONG_LENGTH = "Please enter %d digits";
    /** The red key that clears the typed digits. */
    static final String CLEAR = "C";
    static final String OK = "OK";
    /** Use with String.format: number of attempts left. */
    static final String WRONG_PIN = "Wrong PIN, %d attempts left";
    /** Use with String.format: seconds until the lock ends. */
    static final String LOCKED = "Locked, %d seconds left";

    /** Forgotten PIN (D-142). */
    static final String FORGOT_PIN = "Forgot PIN?";
    static final String BACK_TO_PIN = "Back to PIN";
    static final String SET_DATE = "Choose a secret date to reset your PIN";
    static final String ENTER_DATE = "Enter your secret date to reset your PIN";
    static final String NEW_PIN = "Choose a new PIN";
    static final String NOT_A_DATE = "Not a real date. Type it as DD/MM/YYYY";
    static final String DATE_SAVED = "Remember this date: it resets a forgotten PIN.";
    static final String NEW_PIN_SAVED = "New PIN saved";

    /** What the treasure chest behind the PIN gate says; one is picked each time the gate opens. */
    static final List<String> KEEP_OUT = List.of(
            "I can see you, kid!",
            "Grown-ups only!",
            "No kids in here!",
            "Nice try, kid!");

    private SecurityStrings() {
    }
}
