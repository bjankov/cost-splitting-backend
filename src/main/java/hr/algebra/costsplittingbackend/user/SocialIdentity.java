package hr.algebra.costsplittingbackend.user;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("social_identities")
public class SocialIdentity {

    @Id
    private UUID id;
    private UUID userId;
    private SocialProvider provider;
    private String subject;
    private Instant createdAt = Instant.now();

    protected SocialIdentity() {}

    public SocialIdentity(UUID userId, SocialProvider provider, String subject) {
        this.userId = userId;
        this.provider = provider;
        this.subject = subject;
    }

    public UUID getUserId() { return userId; }
}