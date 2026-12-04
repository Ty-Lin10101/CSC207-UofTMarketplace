package use_case.chat;

/** An inbox entry for one buyer and seller discussing a listing. */
public final class Conversation {
    private final long id;
    private final String listingTitle;
    private final String participant;

    public Conversation(long id, String listingTitle, String participant) {
        this.id = id;
        this.listingTitle = listingTitle;
        this.participant = participant;
    }

    public long getId() {
        return id;
    }

    public String getListingTitle() {
        return listingTitle;
    }

    public String getParticipant() {
        return participant;
    }
}
