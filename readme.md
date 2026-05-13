1. Phân tích bài toán (I/O)

Input: productId (Mã sản phẩm - iPhone 15), userId (Mã khách hàng), quantity (Số lượng mua, mặc định là 1).

Output: * Thành công: Trừ kho thành công, tạo Order mới, trả về thông báo "Đặt hàng thành công".

Thất bại (Hết hàng): Kho < 1, trả về "Sản phẩm đã hết hàng".

Thất bại (Tranh chấp): Hai người cùng mua nốt chiếc cuối cùng, 1 người thành công, 1 người bị đẩy ra với thông báo "Hệ thống đang bận, vui lòng thử lại sau".

2. Đề xuất giải pháp (Optimistic Locking)
   Khi hàng nghìn Request ập đến cùng lúc, nếu để cơ chế mặc định, hai luồng (Thread A và Thread B) sẽ cùng đọc số dư kho là 1, cùng trừ đi 1 và cùng lưu số 0 xuống Database. Kết quả là kho xuất đi 2 máy nhưng chỉ trừ 1 lần -> Over-selling.

Để giải quyết, chúng ta sẽ áp dụng Optimistic Locking (Khóa lạc quan) bằng Annotation @Version.

Cơ chế hoạt động: Thêm một cột version vào bảng Product. Mỗi lần cập nhật kho, Hibernate sẽ tự động tăng version lên 1. Câu lệnh SQL ngầm định sẽ có dạng: UPDATE Product SET stock = 0, version = 2 WHERE id = 1 AND version = 1.

Ngăn chặn bán lố: Nếu Thread A chạy nhanh hơn và cập nhật thành công, version trong Database biến thành 2. Khi Thread B (vốn đang giữ bản ghi có version = 1) cố gắng lưu lại, Hibernate phát hiện version trong DB đã thay đổi, nó sẽ từ chối thao tác và ném ra lỗi OptimisticLockException.

sequenceDiagram
participant Khách Hàng B
participant Khách Hàng A
participant Hibernate
participant Database (Stock=1, Ver=1)

    Khách Hàng A->>Hibernate: Bấm Mua (Thread A)
    Khách Hàng B->>Hibernate: Bấm Mua (Thread B)
    
    Hibernate->>Database: Thread A đọc SP (Stock=1, Ver=1)
    Hibernate->>Database: Thread B đọc SP (Stock=1, Ver=1)
    
    Note over Khách Hàng A, Database: Thread A xử lý nhanh hơn
    Hibernate->>Database: Thread A trừ kho (Stock=0, Ver=2) WHERE Ver=1
    Database-->>Hibernate: Cập nhật thành công (1 row affected)
    Hibernate-->>Khách Hàng A: Báo Thành công!
    
    Note over Khách Hàng B, Database: Thread B cố gắng lưu
    Hibernate->>Database: Thread B trừ kho (Stock=0, Ver=2) WHERE Ver=1
    Database-->>Hibernate: Lỗi! Không tìm thấy bản ghi có Ver=1
    Hibernate-->>Khách Hàng B: Ném lỗi OptimisticLockException -> Báo "Hệ thống bận"