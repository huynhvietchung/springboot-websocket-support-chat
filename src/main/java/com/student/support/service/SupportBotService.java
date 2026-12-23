package com.student.support.service;

import com.student.support.model.ChatMessage;
import com.student.support.model.MessageType;
import com.student.support.model.SenderRole;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

/**
 * Provides instant automated chatbot responses while a customer is waiting for a human agent.
 */
@Service
public class SupportBotService {

    public Optional<ChatMessage> generateReply(String sessionId, String userContent) {
        if (userContent == null || userContent.isBlank()) {
            return Optional.empty();
        }
        String text = userContent.toLowerCase(Locale.ROOT);

        String reply;
        if (text.contains("bảo hành") || text.contains("đổi trả")) {
            reply = "TechZone bảo hành chính hãng 12–24 tháng và hỗ trợ 1 đổi 1 trong 30 ngày nếu có lỗi từ nhà sản xuất ạ.";
        } else if (text.contains("giao hàng") || text.contains("ship") || text.contains("vận chuyển")) {
            reply = "Đơn hàng trên 500.000đ được miễn phí giao hàng toàn quốc (nội thành nhận trong 2–4 giờ, tỉnh 2–3 ngày).";
        } else if (text.contains("đơn hàng") || text.contains("mã đơn") || text.contains("trạng thái")) {
            reply = "Bạn vui lòng cung cấp mã đơn hàng (VD: #TZ12345). Nhân viên CSKH đang tiếp nhận và sẽ kiểm tra ngay cho bạn ạ!";
        } else if (text.contains("nhân viên") || text.contains("tư vấn") || text.contains("cskh")) {
            reply = "Yêu cầu của bạn đang ở hàng đợi ưu tiên. Nhân viên CSKH sẽ tham gia trò chuyện ngay trong giây lát!";
        } else if (text.contains("giá") || text.contains("khuyến mãi") || text.contains("giảm")) {
            reply = "Tất cả sản phẩm trên TechZone đều đang có ưu đãi trả góp 0% và tặng kèm voucher 200.000đ cho đơn từ 5 triệu ạ.";
        } else {
            reply = "TechZone Bot đã ghi nhận câu hỏi của bạn. Nếu cần hỗ trợ chuyên sâu, nhân viên CSKH sẽ vào phòng chat ngay khi sẵn sàng ạ!";
        }

        return Optional.of(new ChatMessage(
                sessionId,
                "TechZone Bot 🤖",
                SenderRole.AGENT,
                reply,
                MessageType.CHAT
        ));
    }
}
