package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberMarker
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GuideScreen(
  isServiceConnected: Boolean,
  onOpenAccessibilitySettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(
          text = "Hướng dẫn sử dụng RoK Macro",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
      }

      item {
        GuideStepCard(
          stepNumber = 1,
          title = "Bật Dịch vụ Trợ năng (Accessibility)",
          description =
            "Vào Cài đặt Trợ năng của máy -> Ứng dụng đã tải xuống -> bật \"RoK Macro\". Ứng dụng chỉ dùng quyền cử chỉ (dispatchGesture) để chạm thay bạn và không đọc nội dung màn hình.",
        )
      }

      item {
        GuideStepCard(
          stepNumber = 2,
          title = "Dùng thử mẫu \"Dò sương tự động\" có sẵn",
          description =
            "Kịch bản 7 bước từ video của bạn đã được cài sẵn (Trại trinh sát -> Nút trinh sát -> Thăm dò -> Chọn ô sương -> Xác nhận -> Gửi -> Về thành phố). Bấm \"Hiện nút nổi\" rồi mở Rise of Kingdoms.",
        )
      }

      item {
        GuideStepCard(
          stepNumber = 3,
          title = "Kiểm tra & Căn chỉnh lệch viền trên máy bạn",
          description =
            "Khi đang ở màn hình game, bấm nút tròn (◎) trên thanh nổi để hiện các vòng số 1–7 đè lên nút trong game. Nếu vị trí lệch tai thỏ hoặc khác tỉ lệ màn hình, mở tab Căn chỉnh để đổi chế độ Fit/Stretch hoặc chỉnh Offset X/Y.",
        )
      }

      item {
        GuideStepCard(
          stepNumber = 4,
          title = "Chấm tọa độ từ bất kỳ video nào khác",
          description =
            "Quay màn hình thao tác (thu hoạch, luyện lính, mở rương...), bấm \"Tạo từ video\", kéo thanh thời gian tới từng khoảnh khắc bấm nút và chạm lên khung hình để đặt điểm 1, 2, 3...",
        )
      }

      if (!isServiceConnected) {
        item {
          Button(
            onClick = onOpenAccessibilitySettings,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = AmberMarker,
                contentColor = ObsidianBg,
              ),
          ) {
            Text("Mở Cài đặt Trợ năng ngay")
          }
        }
      }
    }
  }
}

@Composable
private fun GuideStepCard(stepNumber: Int, title: String, description: String) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, ObsidianOutline),
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier = Modifier.size(32.dp).clip(CircleShape).background(EmeraldDim),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = "$stepNumber", style = MonoSmallStyle, color = EmeraldAccent)
      }
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(text = description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
      }
    }
  }
}
