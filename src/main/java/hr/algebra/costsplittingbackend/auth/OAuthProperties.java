package hr.algebra.costsplittingbackend.auth;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.oauth")
public record OAuthProperties(Google google, Apple apple) {

    public OAuthProperties {
        google = google == null ? new Google(List.of()) : google;
        apple = apple == null ? new Apple("") : apple;
    }

    public record Google(List<String> clientIds) {
        public Google { clientIds = clientIds == null ? List.of() : List.copyOf(clientIds); }
    }

    public record Apple(String clientId) {
        public Apple { clientId = clientId == null ? "" : clientId; }
    }
}