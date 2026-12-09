// Nạp thêm dữ liệu mẫu cho hệ thống bằng API THẬT (đi qua Gateway), gồm:
//   1. Sinh poster SVG cho từng phim vào frontend/public/posters/
//   2. Thêm phim mới và đổi poster cho các phim đã có
//   3. Thêm 2 rạp mới cùng các phòng chiếu (chỉ khi rạp đó chưa có)
//   4. Tạo suất chiếu cho các ngày sắp tới ở tất cả các phòng
//
// Chạy (hệ thống đang chạy, cần Node.js 18 trở lên), đứng ở gốc repo:
//   node database/seed-movies.mjs
//
// An toàn khi chạy lại nhiều lần: phim và rạp đã có thì bỏ qua, suất chiếu trùng giờ thì bỏ qua.
// Hãy chạy lại mỗi khi các suất chiếu cũ đã hết (suất chiếu mẫu ban đầu chỉ có cho 7 ngày).
//
// Tùy chọn (biến môi trường):
//   API_URL=http://localhost:8080   địa chỉ Gateway
//   ADMIN_EMAIL, ADMIN_PASSWORD     tài khoản ADMIN (mặc định admin@cinema.com / admin123)
//   DAYS=7                          số ngày tạo suất chiếu
// Chỉ sinh poster, không gọi API:   node database/seed-movies.mjs --posters-only

import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const BASE = process.env.API_URL || 'http://localhost:8080';
const ADMIN_EMAIL = process.env.ADMIN_EMAIL || 'admin@cinema.com';
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || 'admin123';
const DAYS = Number(process.env.DAYS || 7);
const POSTERS_ONLY = process.argv.includes('--posters-only');

const here = dirname(fileURLToPath(import.meta.url));
const POSTER_DIR = resolve(here, '../frontend/public/posters');

// ============================================================ DỮ LIỆU PHIM
// Tên phim và nội dung là hư cấu (tránh dính bản quyền phim và poster thật).
// releaseOffset: số ngày so với hôm nay (âm là đã ra mắt, dương là sắp ra mắt).
const MOVIES = [
  // ---- 6 phim có sẵn trong dữ liệu mẫu của Movie Service (chỉ cập nhật poster) ----
  { title: 'Hành Trình Về Phương Nam', genre: 'Phiêu lưu', durationMinutes: 131, ageRating: 'T13', status: 'NOW_SHOWING', releaseOffset: -30, description: 'Một nhóm bạn trẻ vượt qua miền sông nước để tìm lại ngôi nhà cũ của gia đình.' },
  { title: 'Mùa Hè Của Ngoại', genre: 'Tâm lý', durationMinutes: 120, ageRating: 'P', status: 'NOW_SHOWING', releaseOffset: -20, description: 'Câu chuyện ấm áp về tình bà cháu trong một mùa hè ở miền quê.' },
  { title: 'Điệp Vụ Bóng Đêm', genre: 'Hành động', durationMinutes: 105, ageRating: 'T16', status: 'NOW_SHOWING', releaseOffset: -15, description: 'Một đặc vụ nghỉ hưu bị kéo trở lại cuộc chơi sau một đêm biến cố.' },
  { title: 'Thành Phố Không Ngủ', genre: 'Hình sự', durationMinutes: 148, ageRating: 'T18', status: 'NOW_SHOWING', releaseOffset: -10, description: 'Cuộc truy lùng kẻ giấu mặt len lỏi qua những con hẻm của đô thị về đêm.' },
  { title: 'Vũ Điệu Cuối Cùng', genre: 'Tình cảm', durationMinutes: 112, ageRating: 'T13', status: 'COMING_SOON', releaseOffset: 14, description: 'Hai vũ công trẻ gặp lại nhau sau mười năm trước đêm diễn lớn.' },
  { title: 'Rừng Thì Thầm', genre: 'Kinh dị', durationMinutes: 98, ageRating: 'T18', status: 'COMING_SOON', releaseOffset: 30, description: 'Đoàn khảo sát rừng nguyên sinh nghe thấy tiếng gọi không thuộc về con người.' },

  // ---- Phim mới: đang chiếu ----
  { title: 'Bão Tố Biển Đông', genre: 'Hành động', durationMinutes: 138, ageRating: 'T16', status: 'NOW_SHOWING', releaseOffset: -7, description: 'Đội cứu hộ trên biển phải chạy đua với siêu bão để cứu một con tàu mắc kẹt giữa khơi xa.' },
  { title: 'Ký Ức Hội An', genre: 'Tình cảm', durationMinutes: 116, ageRating: 'T13', status: 'NOW_SHOWING', releaseOffset: -12, description: 'Cô gái trở về phố cổ bán lại căn nhà của bà và tình cờ gặp lại người bạn thuở nhỏ.' },
  { title: 'Siêu Quậy Phố Cổ', genre: 'Hài', durationMinutes: 102, ageRating: 'P', status: 'NOW_SHOWING', releaseOffset: -5, description: 'Ba đứa trẻ hàng xóm vô tình biến cả khu phố cổ thành sân chơi, và gây ra hàng loạt tình huống dở khóc dở cười.' },
  { title: 'Vụ Án Phố Hàng Bạc', genre: 'Hình sự', durationMinutes: 126, ageRating: 'T16', status: 'NOW_SHOWING', releaseOffset: -18, description: 'Một vụ trộm tại tiệm kim hoàn lâu đời dẫn đến những bí mật bị chôn giấu suốt ba thập kỷ.' },
  { title: 'Biệt Đội Hạt Dẻ', genre: 'Hoạt hình', durationMinutes: 94, ageRating: 'P', status: 'NOW_SHOWING', releaseOffset: -9, description: 'Đàn sóc nhỏ cùng nhau bảo vệ khu rừng khỏi một kế hoạch xây dựng khổng lồ.' },
  { title: 'Ngôi Nhà Số 13', genre: 'Kinh dị', durationMinutes: 101, ageRating: 'T18', status: 'NOW_SHOWING', releaseOffset: -3, description: 'Gia đình chuyển đến ngôi nhà giá rẻ và nhận ra mỗi đêm có một căn phòng mới xuất hiện.' },
  { title: 'Tinh Cầu Cuối Cùng', genre: 'Khoa học viễn tưởng', durationMinutes: 142, ageRating: 'T13', status: 'NOW_SHOWING', releaseOffset: -14, description: 'Khi Trái Đất cạn kiệt tài nguyên, một phi hành đoàn lên đường tìm hành tinh có thể sống được.' },
  { title: 'Con Đường Về Nhà', genre: 'Gia đình', durationMinutes: 108, ageRating: 'P', status: 'NOW_SHOWING', releaseOffset: -22, description: 'Hai anh em lạc nhau giữa chuyến tàu Tết và cùng tìm đường về với mẹ.' },
  { title: 'Bánh Mì Ông Sáu', genre: 'Hài', durationMinutes: 110, ageRating: 'T13', status: 'NOW_SHOWING', releaseOffset: -11, description: 'Tiệm bánh mì đầu hẻm đứng trước nguy cơ đóng cửa và cuộc giải cứu bất ngờ của cả xóm.' },
  { title: 'Đường Đua Thép', genre: 'Thể thao', durationMinutes: 122, ageRating: 'T13', status: 'NOW_SHOWING', releaseOffset: -8, description: 'Tay đua trẻ từ vùng quê tìm cách vượt qua chấn thương để bước vào giải đua lớn nhất năm.' },
  { title: 'Lời Hứa Dưới Mưa', genre: 'Tình cảm', durationMinutes: 119, ageRating: 'T16', status: 'NOW_SHOWING', releaseOffset: -4, description: 'Một lời hứa trong cơn mưa năm cuối đại học và mười năm sau, hai người gặp lại đúng nơi cũ.' },

  // ---- Phim mới: sắp chiếu ----
  { title: 'Đêm Hội Trăng Rằm', genre: 'Phiêu lưu', durationMinutes: 124, ageRating: 'T13', status: 'COMING_SOON', releaseOffset: 10, description: 'Cậu bé lạc vào thế giới đèn lồng trong đêm Trung thu và phải tìm đường quay về trước bình minh.' },
  { title: 'Kẻ Săn Bóng Tối', genre: 'Hành động', durationMinutes: 133, ageRating: 'T18', status: 'COMING_SOON', releaseOffset: 21, description: 'Một cựu biệt kích truy đuổi tổ chức buôn lậu ngầm xuyên qua các thành phố cảng.' },
  { title: 'Tiệm Trà Cuối Phố', genre: 'Tâm lý', durationMinutes: 105, ageRating: 'P', status: 'COMING_SOON', releaseOffset: 17, description: 'Mỗi vị khách ghé tiệm trà nhỏ đều để lại một câu chuyện, và một người chủ tiệm lặng lẽ lắng nghe.' },
  { title: 'Cuộc Phiêu Lưu Của Mèo Mướp', genre: 'Hoạt hình', durationMinutes: 92, ageRating: 'P', status: 'COMING_SOON', releaseOffset: 25, description: 'Chú mèo mướp nhà hàng xóm bỗng lạc vào thành phố lớn và kết bạn với những người bạn bốn chân.' },

  // ---- Phim mới: ngừng chiếu ----
  { title: 'Hồi Ức Mùa Thu', genre: 'Tâm lý', durationMinutes: 112, ageRating: 'T13', status: 'ENDED', releaseOffset: -95, description: 'Người cha già kể lại những mùa thu đã qua cho cô con gái sắp đi xa.' },
];

// Cặp màu gradient cho poster theo thể loại
const PALETTE = {
  'Hành động': ['#7f1d1d', '#ea580c'],
  'Phiêu lưu': ['#064e3b', '#0ea5e9'],
  'Tâm lý': ['#312e81', '#a78bfa'],
  'Hình sự': ['#111827', '#4b5563'],
  'Tình cảm': ['#9d174d', '#fb7185'],
  'Kinh dị': ['#020617', '#7f1d1d'],
  'Hài': ['#b45309', '#fbbf24'],
  'Khoa học viễn tưởng': ['#1e1b4b', '#06b6d4'],
  'Hoạt hình': ['#0f766e', '#facc15'],
  'Gia đình': ['#0369a1', '#86efac'],
  'Thể thao': ['#14532d', '#f97316'],
};

// ============================================================ RẠP VÀ PHÒNG MỚI
// Chỉ tạo khi rạp (theo tên) chưa tồn tại. Mỗi phòng: [tên, số hàng, số ghế mỗi hàng]
const NEW_CINEMAS = [
  {
    name: 'Cinema Sao Việt - Gò Vấp',
    address: '88 Quang Trung, Quận Gò Vấp',
    city: 'TP.HCM',
    rooms: [['Phòng 1', 8, 12], ['Phòng 2', 7, 10], ['Phòng 3', 6, 8]],
  },
  {
    name: 'Cinema Sao Việt - Bình Thạnh',
    address: '210 Điện Biên Phủ, Quận Bình Thạnh',
    city: 'TP.HCM',
    rooms: [['Phòng 1', 9, 12], ['Phòng 2', 7, 10]],
  },
];

// Khung giờ chiếu trong ngày và giá ghế thường. Cách nhau 3 tiếng nên phim dài đến 150 phút
// (cộng 15 phút dọn phòng) vẫn không chồng lên suất kế tiếp.
const SLOTS = [
  { hour: 9, minute: 0, price: 65000 },
  { hour: 12, minute: 0, price: 75000 },
  { hour: 15, minute: 0, price: 80000 },
  { hour: 18, minute: 0, price: 95000 },
  { hour: 21, minute: 0, price: 100000 },
];

// ============================================================ TIỆN ÍCH
const pad = (n) => String(n).padStart(2, '0');
const dateKey = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const dateTimeKey = (d) => `${dateKey(d)}T${pad(d.getHours())}:${pad(d.getMinutes())}:00`;

const slugOf = (title) =>
  title
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/(^-|-$)/g, '');

const posterPathOf = (title) => `/posters/${slugOf(title)}.svg`;

const esc = (text) =>
  String(text).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

function wrap(text, maxChars) {
  const lines = [];
  let current = '';
  for (const word of text.split(' ')) {
    if (!current) current = word;
    else if (`${current} ${word}`.length <= maxChars) current += ` ${word}`;
    else {
      lines.push(current);
      current = word;
    }
  }
  if (current) lines.push(current);
  return lines;
}

// ============================================================ POSTER SVG
function posterSvg(movie) {
  const [c1, c2] = PALETTE[movie.genre] ?? ['#1f2937', '#6b7280'];
  const lines = wrap(movie.title, 14);
  // Cỡ chữ co theo dòng dài nhất (chữ đậm rộng khoảng 0,72 lần cỡ chữ) để tiêu đề không tràn khỏi poster
  const longest = Math.max(...lines.map((line) => line.length));
  const size = Math.max(20, Math.min(38, Math.floor(256 / (longest * 0.72))));
  const lineHeight = size + 8;
  const lastBaseline = 372;
  const firstBaseline = lastBaseline - (lines.length - 1) * lineHeight;
  const genreBaseline = firstBaseline - size - 12;

  const titleText = lines
    .map((line, i) => `<text x="22" y="${firstBaseline + i * lineHeight}" font-size="${size}" font-weight="800" fill="#ffffff">${esc(line)}</text>`)
    .join('\n    ');

  return `<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 300 450" width="300" height="450" font-family="'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif">
  <title>${esc(movie.title)}</title>
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="${c1}"/>
      <stop offset="1" stop-color="${c2}"/>
    </linearGradient>
    <linearGradient id="shade" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#000000" stop-opacity="0"/>
      <stop offset="1" stop-color="#000000" stop-opacity="0.8"/>
    </linearGradient>
  </defs>
  <rect width="300" height="450" fill="url(#bg)"/>
  <circle cx="250" cy="90" r="120" fill="#ffffff" fill-opacity="0.08"/>
  <circle cx="30" cy="250" r="90" fill="#ffffff" fill-opacity="0.06"/>
  <circle cx="170" cy="190" r="45" fill="#ffffff" fill-opacity="0.07"/>
  <rect y="150" width="300" height="300" fill="url(#shade)"/>
  <rect x="16" y="16" width="${movie.ageRating.length * 9 + 22}" height="24" rx="6" fill="#000000" fill-opacity="0.55"/>
  <text x="27" y="33" font-size="13" font-weight="700" fill="#ffffff">${esc(movie.ageRating)}</text>
  <text x="22" y="${genreBaseline}" font-size="12" letter-spacing="3" fill="#ffffff" fill-opacity="0.85">${esc(movie.genre.toUpperCase())}</text>
  <g>
    ${titleText}
  </g>
  <line x1="22" y1="398" x2="278" y2="398" stroke="#ffffff" stroke-opacity="0.3"/>
  <text x="22" y="422" font-size="10" letter-spacing="4" fill="#ffffff" fill-opacity="0.7">CINEMA SAO VIỆT</text>
  <text x="278" y="422" font-size="10" text-anchor="end" fill="#ffffff" fill-opacity="0.7">${movie.durationMinutes} PHÚT</text>
</svg>
`;
}

function writePosters() {
  mkdirSync(POSTER_DIR, { recursive: true });
  for (const movie of MOVIES) {
    writeFileSync(resolve(POSTER_DIR, `${slugOf(movie.title)}.svg`), posterSvg(movie), 'utf8');
  }
  console.log(`Đã sinh ${MOVIES.length} poster vào ${POSTER_DIR}`);
}

// ============================================================ GỌI API
async function api(method, path, body, token) {
  let res;
  try {
    res = await fetch(`${BASE}${path}`, {
      method,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch (err) {
    throw new Error(`Không kết nối được ${BASE}. Hệ thống đã chạy chưa? (${err.message})`);
  }

  const text = await res.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    /* phản hồi không phải JSON */
  }
  if (!res.ok) {
    const error = new Error(data?.message || `HTTP ${res.status}`);
    error.status = res.status;
    throw error;
  }
  return data;
}

async function seedMovies(token) {
  const existing = await api('GET', '/api/movies');
  const byTitle = new Map(existing.map((m) => [m.title, m]));
  let created = 0;
  let updated = 0;

  for (const movie of MOVIES) {
    const posterUrl = posterPathOf(movie.title);
    const found = byTitle.get(movie.title);

    if (found) {
      // Phim đã có: giữ nguyên dữ liệu trên máy chủ, chỉ đổi poster
      if (found.posterUrl !== posterUrl) {
        const { id, ...rest } = found;
        await api('PUT', `/api/movies/${id}`, { ...rest, posterUrl }, token);
        updated++;
      }
      continue;
    }

    const release = new Date();
    release.setDate(release.getDate() + movie.releaseOffset);
    await api(
      'POST',
      '/api/movies',
      {
        title: movie.title,
        description: movie.description,
        genre: movie.genre,
        durationMinutes: movie.durationMinutes,
        releaseDate: dateKey(release),
        posterUrl,
        trailerUrl: null,
        ageRating: movie.ageRating,
        status: movie.status,
      },
      token,
    );
    created++;
  }
  console.log(`Phim: thêm mới ${created}, cập nhật poster ${updated}`);
}

async function seedCinemas(token) {
  const existing = await api('GET', '/api/cinemas');
  const names = new Set(existing.map((c) => c.name));
  let cinemasCreated = 0;
  let roomsCreated = 0;

  for (const cinema of NEW_CINEMAS) {
    if (names.has(cinema.name)) continue;
    const { id } = await api('POST', '/api/cinemas', { name: cinema.name, address: cinema.address, city: cinema.city }, token);
    cinemasCreated++;
    for (const [name, totalRows, seatsPerRow] of cinema.rooms) {
      await api('POST', `/api/cinemas/${id}/rooms`, { name, totalRows, seatsPerRow }, token);
      roomsCreated++;
    }
  }
  console.log(`Rạp: thêm mới ${cinemasCreated} rạp, ${roomsCreated} phòng`);
}

async function seedShowtimes(token) {
  const movies = (await api('GET', '/api/movies', undefined, token)).filter((m) => m.status === 'NOW_SHOWING');
  const cinemaList = await api('GET', '/api/cinemas');
  const rooms = [];
  for (const cinema of cinemaList) {
    const detail = await api('GET', `/api/cinemas/${cinema.id}`);
    rooms.push(...detail.rooms);
  }
  if (movies.length === 0 || rooms.length === 0) {
    console.log('Chưa có phim đang chiếu hoặc phòng chiếu, bỏ qua bước tạo suất chiếu.');
    return;
  }

  const now = new Date();
  let created = 0;
  let overlapped = 0;
  const problems = [];

  for (let day = 0; day < DAYS; day++) {
    for (let r = 0; r < rooms.length; r++) {
      for (let s = 0; s < SLOTS.length; s++) {
        const start = new Date();
        start.setDate(start.getDate() + day);
        start.setHours(SLOTS[s].hour, SLOTS[s].minute, 0, 0);
        if (start <= now) continue; // bỏ qua giờ đã qua của hôm nay

        // Xoay vòng phim theo phòng, khung giờ và ngày để lịch chiếu đa dạng
        const movie = movies[(r * 3 + s + day) % movies.length];
        try {
          await api(
            'POST',
            '/api/showtimes',
            { movieId: movie.id, roomId: rooms[r].id, startTime: dateTimeKey(start), basePrice: SLOTS[s].price },
            token,
          );
          created++;
        } catch (err) {
          if (err.status === 409) overlapped++; // phòng đã có suất khác giờ này
          else if (problems.length < 3) problems.push(`${dateTimeKey(start)} phòng ${rooms[r].id}: ${err.message}`);
        }
      }
    }
  }

  console.log(`Suất chiếu: tạo mới ${created}, bỏ qua ${overlapped} suất trùng giờ với suất đã có`);
  problems.forEach((p) => console.log(`  Lỗi khác: ${p}`));
}

// ============================================================ CHẠY
async function main() {
  writePosters();
  if (POSTERS_ONLY) return;

  console.log(`Đăng nhập ${ADMIN_EMAIL} tại ${BASE} ...`);
  let token;
  try {
    ({ token } = await api('POST', '/api/auth/login', { email: ADMIN_EMAIL, password: ADMIN_PASSWORD }));
  } catch (err) {
    if (err.status === 401) {
      throw new Error('Sai email hoặc mật khẩu ADMIN. Đặt đúng bằng ADMIN_EMAIL và ADMIN_PASSWORD rồi chạy lại.');
    }
    throw err;
  }

  await seedMovies(token);
  await seedCinemas(token);
  await seedShowtimes(token);
  console.log('Xong. Tải lại trang web để xem dữ liệu mới.');
}

main().catch((err) => {
  console.error(`Lỗi: ${err.message}`);
  process.exit(1);
});
