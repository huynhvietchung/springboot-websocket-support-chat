package com.student.support.controller;

import com.student.support.model.Product;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Provides the product catalog for the TechZone storefront.
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private static final List<Product> PRODUCTS = List.of(
            new Product("P-01", "MacBook Air M3 13\"", "Laptop", 27990000, "Bán chạy", "Chip Apple M3, RAM 16GB, SSD 256GB, màn hình Liquid Retina.", "MBA-M3"),
            new Product("P-02", "Tai nghe Sony WH-1000XM5", "Âm thanh", 6490000, "Giảm 15%", "Chống ồn chủ động ANC hàng đầu, pin 30 giờ, sạc nhanh USB-C.", "XM5"),
            new Product("P-03", "Bàn phím cơ Keychron K2 Pro", "Phụ kiện", 2150000, "Mới", "Kết nối Bluetooth/USB-C, Hot-swap, hỗ trợ QMK/VIA cho Mac & Win.", "K2-PRO"),
            new Product("P-04", "Chuột Logitech MX Master 3S", "Phụ kiện", 2290000, "Phổ biến", "Cảm biến 8000 DPI, cuộn MagSpeed siêu êm, kết nối 3 thiết bị.", "MX-3S"),
            new Product("P-05", "iPad Air M2 11\" WiFi", "Tablet", 16490000, "Hot", "Chip M2 mạnh mẽ, hỗ trợ Apple Pencil Pro, màn hình sắc nét.", "IPAD-M2"),
            new Product("P-06", "Apple Watch Series 10", "Đồng hồ", 10990000, "Mới", "Màn hình OLED rộng hơn, đo nhịp tim, theo dõi giấc ngủ & tập luyện.", "AW-S10"),
            new Product("P-07", "Màn hình Dell UltraSharp 27\" 4K", "Màn hình", 12800000, "Pro", "Độ phân giải 4K IPS, chuẩn màu 98% DCI-P3, cổng USB-C 90W.", "U2723QE"),
            new Product("P-08", "Sạc dự phòng Anker 20000mAh", "Phụ kiện", 1190000, "Tiết kiệm", "Sạc nhanh PD 65W cho cả laptop và điện thoại, màn hình LED.", "ANK-65W")
    );

    @GetMapping
    public List<Product> getProducts() {
        return PRODUCTS;
    }
}
