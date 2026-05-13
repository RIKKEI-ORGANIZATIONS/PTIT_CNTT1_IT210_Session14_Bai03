import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.StaleObjectStateException;
import javax.persistence.OptimisticLockException;

public class FlashSaleService {

    public void processFlashSale(Long productId, Long userId) {
        Session session = HibernateUtils.getSessionFactory().openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            // 1. Đọc dữ liệu sản phẩm
            Product product = session.get(Product.class, productId);
            if (product == null) {
                throw new RuntimeException("Sản phẩm không tồn tại!");
            }

            // 2. Kiểm tra tồn kho
            if (product.getStock() <= 0) {
                System.out.println("Rất tiếc! Sản phẩm đã hết hàng.");
                return; // Kết thúc sớm
            }

            // 3. Trừ kho
            product.setStock(product.getStock() - 1);
            session.update(product);

            // 4. Giả lập việc tạo Đơn hàng (Order)
            Order newOrder = new Order();
            newOrder.setProductId(productId);
            newOrder.setUserId(userId);
            newOrder.setStatus("PENDING");
            session.save(newOrder);

            // 5. Chốt giao dịch
            transaction.commit();
            System.out.println("Chúc mừng bạn đã săn được iPhone 15!");

        } catch (OptimisticLockException | StaleObjectStateException e) {
            // BẮT BẪY TRANH CHẤP: Khi 2 người cùng mua món đồ cuối cùng
            if (transaction != null) {
                transaction.rollback();
            }
            System.out.println("Hệ thống đang bận, vui lòng thử lại sau!");

        } catch (Exception e) {
            // Xử lý các lỗi hệ thống thông thường khác
            if (transaction != null) {
                transaction.rollback();
            }
            System.out.println("Lỗi hệ thống: " + e.getMessage());
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }
}