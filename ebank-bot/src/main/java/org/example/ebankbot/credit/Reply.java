package org.example.ebankbot.credit;

/**
 * Réponse du flux de crédit : un texte, et éventuellement les boutons Confirmer / Annuler
 * rattachés à un brouillon précis (confirmDraftId).
 */
public record Reply(String text, String confirmDraftId) {

    public static Reply plain(String text) {
        return new Reply(text, null);
    }

    public static Reply withButtons(String text, String draftId) {
        return new Reply(text, draftId);
    }

    public boolean hasButtons() {
        return confirmDraftId != null;
    }
}
