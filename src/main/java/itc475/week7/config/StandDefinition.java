package itc475.week7.config;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class StandDefinition {

    private String position;
    private int availableSeats;
    private int preferredSeats;
    private BigDecimal discountPrice;
    private List<String> reservedSeats = new ArrayList<>();

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    public void setAvailableSeats(int availableSeats) {
        this.availableSeats = availableSeats;
    }

    public int getPreferredSeats() {
        return preferredSeats;
    }

    public void setPreferredSeats(int preferredSeats) {
        this.preferredSeats = preferredSeats;
    }

    public BigDecimal getDiscountPrice() {
        return discountPrice;
    }

    public void setDiscountPrice(BigDecimal discountPrice) {
        this.discountPrice = discountPrice;
    }

    public List<String> getReservedSeats() {
        return reservedSeats;
    }

    public void setReservedSeats(List<String> reservedSeats) {
        this.reservedSeats = reservedSeats;
    }
}
