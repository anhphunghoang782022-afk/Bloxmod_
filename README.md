# Blox Fruits & Sandevistan (Fabric 1.21.11)

Mod fan-made cho **Minecraft Java 1.21.11 + Fabric**: Sandevistan (Cyberpunk) và 3 trái ác quỷ lấy cảm hứng từ Blox Fruits:
**Dough V2**, **Ice V2**, **Tiger (Hổ/Sói)**. Không dùng asset gốc, texture là pixel-art tự vẽ (thay bằng file của bạn ở
`src/main/resources/assets/bloxmod/textures/item/`).

## Build
### Cách 1: trên máy bạn
Cần **JDK 21 trở lên**.

```
./gradlew build          (Windows: gradlew.bat build)
```
File mod nằm ở `build/libs/bloxmod-1.0.0.jar` (không phải file `-sources`). Bỏ vào thư mục `mods` cùng
**Fabric Loader** và **Fabric API** cho 1.21.11. Chạy thử trong dev: `./gradlew runClient`.

### Cách 2: để GitHub build giúp (không cần cài gì)
1. Tạo repo mới trên github.com, upload toàn bộ nội dung thư mục này (kể cả thư mục `.github`).
2. Vào tab **Actions** > workflow **build** (nếu chưa chạy thì bấm **Run workflow**).
3. Khi chạy xong, mở lần chạy đó, kéo xuống **Artifacts**, tải `bloxmod-jar`. Trong zip có `bloxmod-1.0.0.jar`.

Nếu Gradle báo không tìm thấy `yarn` hoặc Fabric API: mở https://fabricmc.net/develop , chọn 1.21.11 và sửa
`yarn_mappings`, `loader_version`, `fabric_api_version` trong `gradle.properties`.

## Lấy vật phẩm
Creative: tab **Blox Fruits & Sandevistan**. Hoặc lệnh:
```
/give @s bloxmod:sandevistan
/give @s bloxmod:dough_v2
/give @s bloxmod:ice_v2
/give @s bloxmod:tiger
```
Sinh tồn: có công thức craft (đều cần 1 táo vàng ở giữa, Sandevistan cần phôi netherite + khối redstone + mắt Ender + kim cương).

## Điều khiển (đổi trong Options > Controls)
| Phím | Tác dụng |
|---|---|
| Z / X / C / V / R | Chiêu 1-5 của trái đang **cầm ở tay chính** (R là chiêu "F", vì F của Minecraft là đổi tay) |
| G | Bật/tắt Sandevistan (cần mang theo trong túi đồ). Chuột phải vào item cũng được |

## Sandevistan
Bật lên: Speed V, Haste IV, Strength II, Jump II, Resistance; mọi sinh vật/người chơi trong 18 block bị làm chậm
(Slowness V + Weakness II), đạn bay chậm lại, để lại bóng mờ xanh/hồng. Chạy tối đa 18 giây rồi **quá nhiệt**
(buồn nôn, yếu, chậm, mất 2 tim) và phải chờ nguội (10 giây + thời gian đã chạy).

## Trái ác quỷ
**Dough V2**: Z Missile Jab (lao tới), X Pastry River (sóng bột nâng + làm chậm), C Piercing Clothesline (quét rồi đập),
V Dough Fist Fusillade (mưa nắm đấm), F Scorching Donut (lăn nhanh, đốt kẻ địch chạm vào).

**Ice V2**: Z Ice Spears (5 giáo băng), X Glacial Surge (tường băng + hất văng), C Frozen Dragon (rồng băng đáp xuống điểm ngắm),
V Absolute Zero (sóng đóng băng 14 block), F Ice Skating (trượt trên vệt băng). Bị động: đi trên mặt nước, miễn nhiễm đóng băng.

**Tiger**: Z Rending Claws (lao + 3 nhát vuốt), X Pounce (vồ + đập đất), C Savage Howl (tiếng hú sói: làm yếu + đánh dấu),
V Blazing Form (cần Thanh lửa >= 50), F Prowl (chạy nhanh, nhảy cao, nhìn đêm). **Hunt**: chiêu nào trúng địch sẽ reset hồi chiêu
các chiêu còn lại và nạp Thanh lửa. Bị động: Speed I + Jump I.

## Ghi chú
- Khối băng/đất đóng băng là tạm thời và được trả về như cũ; tắt server bình thường cũng sẽ trả lại hết.
- Chiêu thức dùng ngay trên server nên chơi multiplayer được (mọi người chơi cần cài mod).
- Hồi chiêu lưu trong bộ nhớ, reset khi khởi động lại server.
