package itc475.week7.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stadium")
public class StadiumProperties {

    private List<StandDefinition> stands = new ArrayList<>();

    public List<StandDefinition> getStands() {
        return stands;
    }

    public void setStands(List<StandDefinition> stands) {
        this.stands = stands;
    }
}
