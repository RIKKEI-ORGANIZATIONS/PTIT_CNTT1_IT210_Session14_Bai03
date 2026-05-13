import javax.persistence.*;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private Integer stock;

    // "Vũ khí" chống bán lố: Khóa lạc quan
    @Version
    private Long version;

    // Getters & Setters...
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
}