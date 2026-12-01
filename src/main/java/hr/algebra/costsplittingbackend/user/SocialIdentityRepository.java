package hr.algebra.costsplittingbackend.user;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.CrudRepository;

public interface SocialIdentityRepository extends CrudRepository<SocialIdentity, UUID> {
    Optional<SocialIdentity> findByProviderAndSubject(SocialProvider provider, String subject);
}