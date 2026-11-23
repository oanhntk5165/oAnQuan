/**
 * Giao diện chat cộng đồng: tải các tin gần nhất, gửi tin mới và ghép tin realtime
 * với lịch sử đã tải để tránh hiện trùng. Việc lưu trữ và phát tin do backend đảm nhiệm.
 */
import { useEffect, useLayoutEffect, useRef, useState } from "react";
import Icon from "../shared/components/Icon.jsx";

// gộp danh sách tin nhắn (tin nhắn hiện tại, tin nhắn mới)
function mergeMessages(current, incoming) {
  const byId = new Map(current.map((message) => [message.id, message]));
  // thêm tin nhắn mới
  incoming.forEach((message) => byId.set(message.id, message));
  // sắp xếp tin nhắn theo ID
  return [...byId.values()].sort((a, b) => BigInt(a.id) < BigInt(b.id) ? -1 : BigInt(a.id) > BigInt(b.id) ? 1 : 0);
}

export default function CommunityChat({ auth, // thông tin người chơi
                                        connected, // trạng thái kết nối
                                        onlineCount, // số người trực tuyến
                                        events, // các tin nhắn mới nhận được
                                        request, // hàm gửi yêu cầu đến server
                                        visible // hiện thị chức năng chat (có/ không)
                                      }) {
  const [open, setOpen] = useState(false); // cửa sổ chat đóng/ mở
  const [unread, setUnread] = useState(false); // tin nhắn chưa được đọc
  const [messages, setMessages] = useState([]); // danh sách tin nhắn
  const [draft, setDraft] = useState(""); // nội dung đang nhập
  const [hasMore, setHasMore] = useState(false); // tin nhắn cũ chưa được tải
  const [loading, setLoading] = useState(false); 
  const [sending, setSending] = useState(false); 
  const [error, setError] = useState("");
  const [reload, setReload] = useState(0); // số yêu cầu tải lại lịch sử chat
  
  const list = useRef(null); // khu vực hiển thị tin nhắn
  const input = useRef(null); //ô nhập tin nhắ
  const launcher = useRef(null); // nút mở chat
  const atBottom = useRef(true); // kiểm tra người chơi đang xem cuối danh sách tin nhắn không
  const prepend = useRef(null); // lưu vị trí cuộn trước khi tải thêm tin nhắn cũ
  const seenEvent = useRef(null); // lưu ID sự kiện cuối cùng đã xử lý
  const generation = useRef(0); // đếm phiên yêu cầu
  const busy = useRef(false); // ngăn nhiều yêu cầu tải lịch sử đồng thời
  const loaded = useRef(false); // đánh dấu lịch sử tin nhắn đã được tải thành công
  const latest = useRef(null); // lưu id tin nhắn mới nhất được ghi nhận
  const viewing = useRef(false); // người chơi có đang xem cửa sổ chat không
  viewing.current = open && visible;

  // khi mở chat
  useLayoutEffect(() => {
    if (open && visible) { setUnread(false); // xoá thông báo chưa đọc tin nhắn
                          atBottom.current = true; // đánh dấu đang ở cuối danh sách
                          input.current?.focus(); // tự động focus ô nhập
                        }
  }, [open, visible]);

  // events là luồng tin realtime; ID giúp bỏ qua các event đã xử lý.
  useEffect(() => {
    // kiểm tra danh sách tin nhắn mới
    if (!events.length) return;
    // lấy danh sách tin nhắn có id lớn hơn id sự kiện cuối cùng đã xử lý
    const fresh = events.filter((message) => seenEvent.current === null || BigInt(message.id) > BigInt(seenEvent.current));
    if (!fresh.length) return;
    // cập nhật id sự kiện cuối cùng
    seenEvent.current = fresh[fresh.length - 1].id;
    // thêm tin nhắn vào giao diện
    setMessages((current) => mergeMessages(current, fresh));
    // nếu có tin nhắn mới từ người khác mà người chơi không xem chat thì bật thông báo
    if (!viewing.current && fresh.some((message) => message.userId !== auth.userId)) setUnread(true);
  }, [events, auth.userId]);

  // Request lấy lịch sử ban đầu; generation chặn kết quả cũ sau mất kết nối/tải lại.
  useEffect(() => {
    // tạo phiên yêu cầu
    const version = ++generation.current;
    busy.current = false;
    setLoading(false);
    // kiemr tra kết nối
    if (!connected) return;
    busy.current = true;
    setLoading(true);
    setError("");
    // gửi yêu cầu lấy danh sách tin nhắn
    request("community_history").then((result) => {
      // nếu phiên yêu cầu không còn hợp lệ thì bỏ qua kết quả
      if (version !== generation.current) return;
      // kiển tra lúc kết nối lại có tin nhắn mới không, có thì bật thông báo chưa đọc
      if (loaded.current && latest.current && !viewing.current && result.messages.some(
        (message) => BigInt(message.id) > BigInt(latest.current) && message.userId !== auth.userId)) setUnread(true);
      // gộp tin nhắn mới nhất của máy chủ và tin nhắn hiện có
      setMessages((current) => mergeMessages(result.messages, current.filter((message) =>
        result.messages.length && BigInt(message.id) > BigInt(result.messages[result.messages.length - 1].id))));
      // cập nhật xem còn tin nhắn cũ không
      setHasMore(result.hasMore);
      // đánh dấu đã tải và cuộn xuống cuối
      loaded.current = true;
      atBottom.current = true;
    }).catch((failure) => { if (version === generation.current) setError(failure.message); })
      .finally(() => { if (version === generation.current) { busy.current = false; setLoading(false); } });
    return () => { generation.current++; };
  }, [connected, request, auth.userId, reload]);

  // tự động cuộn tin nhắn
  useLayoutEffect(() => {
    latest.current = messages.at(-1)?.id || latest.current;
    if (!open || !visible || !list.current) return;
    // vừa tải thêm tin nhắn cũ
    if (prepend.current) {
      list.current.scrollTop = prepend.current.top + list.current.scrollHeight - prepend.current.height;
      prepend.current = null;
    } 
    // đang ở cuối danh sách
    else if (atBottom.current) list.current.scrollTop = list.current.scrollHeight;
  }, [messages, open, visible]);

  // tải tin nhắn cũ
  // Phân trang bằng ID tin đầu danh sách và giữ nguyên vị trí cuộn hiện tại.
  async function loadOlder() {
    // nếu đang có yêu cầu tải khác, mất kết nối, không có tin nhắn cũ và danh sách hiện tại trống thì dừng
    if (busy.current || !connected || !hasMore || !messages.length) return;
    // đánh dấu trang và lưu phiên hiện tại
    busy.current = true;
    setLoading(true);
    setError("");
    const version = generation.current;
    try {
      // gửi yêu cầu tải tin nhắn cũ
      const result = await request("community_history", { before: messages[0].id });
      if (version !== generation.current) return;
      // lưu vị trí cuộn
      if (list.current) prepend.current = { top: list.current.scrollTop, height: list.current.scrollHeight };
      // gộp tin nhắn mới nhất của máy chủ và tin nhắn hiện có 
      setMessages((current) => mergeMessages(current, result.messages));
      // cập nhật xem còn tin nhắn cũ không
      setHasMore(result.hasMore);
    } catch (failure) { if (version === generation.current) setError(failure.message); }
    finally { if (version === generation.current) { busy.current = false; setLoading(false); } }
  }

  // gửi tin nhắn
  async function send(event) {
    event.preventDefault();
    // kiểm tra tin nhắn rỗng (toàn khoảng trắng), quá 500 kí tự, có tin nhắn trước đo và mất kết nối không
    if (!draft.trim() || draft.length > 500 || sending || !connected) return;
    // bật trạng thái gửi
    setSending(true);
    setError("");
    try {
      // gửi tin nhắn đến máy chủ
      const message = await request("community_send", { content: draft });
      //cập nhật giao diện
      // đánh dấu cần cuộn xuống
      atBottom.current = true;
      // thêm tin nhawnsvaof danh sách
      setMessages((current) => mergeMessages(current, [message]));
      // xoá nội dung trong ô nhập
      setDraft("");
      // đưa con trỏ trở lại ô nhập
      input.current?.focus();
    } catch (failure) { setError(failure.message); }
    finally { setSending(false); }
  }

  // đóng cửa sổ chat
  function close() { setOpen(false); requestAnimationFrame(() => launcher.current?.focus()); }
  // ẩn chức năng chat
  if (!visible) return null;
  return <div className="community-chat">
    {/* chat đóng hiển thị nút mở chat */}
    {!open ? <button ref={launcher} className="community-launcher" onClick={() => setOpen(true)} aria-expanded="false" aria-controls="community-window">
      <Icon name="chat" size={30} />
      <span>Chat cộng đồng</span>
      {unread && <span className="community-unread" role="status" aria-label="Có tin nhắn mới" />}
    </button> : 

    // chat đang mở
    <section id="community-window" className="community-window" role="dialog" aria-label="Chat cộng đồng" onKeyDown={(event) => { if (event.key === "Escape") close(); }}>
      <header className="community-heading">
        <Icon name="chat" size={25} />
        
        <h2>Chat cộng đồng</h2>
        
        <span className="community-online">
          <Icon name="people" size={17} />
          {connected ? `${onlineCount ?? "–"} online` : "Offline"}
        </span>
        
        <button onClick={close} aria-label="Đóng chat cộng đồng">
          <Icon name="close" size={27} />
        </button>
      </header>

      <div className="community-paper">
        {!connected && <p className="community-status" role="status">Mất kết nối. Đang kết nối lại…</p>}
        {/* hiển thị tin nhắn */}
        <div ref={list} className="community-messages" role="log" aria-label="Tin nhắn cộng đồng" aria-live="polite"
          // xử lý cuộn tin nhắn
          onScroll={() => {
            const node = list.current;
            // kiểm tra có đang ở cuối danh sách không
            atBottom.current = node.scrollHeight - node.scrollTop - node.clientHeight < 60;
            // tải tin nhắn cữ
            if (node.scrollTop < 24) void loadOlder();
          }}>

          {/* nút xem tin nhắn trước đó */}
          {hasMore && <button className="community-older" onClick={loadOlder} disabled={loading || !connected}>Tin nhắn trước đó</button>}
          
          {/* hiển thị trạng thái đang tải */}
          {loading && <p className="community-empty" role="status">Đang tải tin nhắn…</p>}
          
          {/* khi chưa có tin nhắn */}
          {!messages.length && !loading && <p className="community-empty">Chào bạn! Hãy bắt đầu câu chuyện với mọi người.</p>}
          
          {/* hiển thị từng tin nhắn */}
          {messages.map((message) => <article key={message.id} className={`community-message ${message.userId === auth.userId ? "is-own" : ""}`}>
            <strong>{message.username}:</strong>{" "}<span>{message.content}</span>
            <time dateTime={message.sentAt}>{new Date(message.sentAt).toLocaleTimeString("vi-VN", { hour: "2-digit", minute: "2-digit" })}</time>
          </article>)}
        </div>

        {/* hiển thị lỗi */}
        {error && <p className="community-error" role="alert">{error}{!messages.length && connected &&
          <button className="community-older" onClick={() => setReload((value) => value + 1)} disabled={loading}>Thử tải lại</button>}</p>}
        
        {/* form nhập và gửi tin nhắn */}
        <form className="community-compose" onSubmit={send}>
          <label className="community-input-wrap"><span className="sr-only">Nội dung tin nhắn</span>
            {/* ô nhập tin nhắn */}
            <input ref={input} value={draft} maxLength={500} placeholder="Nhập tin nhắn..." disabled={!connected || sending}
              onChange={(event) => setDraft(event.target.value)}
              // xử lý nút enter
              onKeyDown={(event) => { if (event.key === "Enter" && event.nativeEvent.isComposing) event.preventDefault(); }} />
            <Icon name="leaf" size={24} />
          </label>
          {/* nút gửi */}
          <button className="community-send" type="submit" disabled={!connected || sending || !draft.trim()} aria-label="Gửi tin nhắn"><Icon name="send" size={25} /></button>
          {/* đếm ký tự được giới hạn là <= 500 */}
          <small className="community-counter">{draft.length}/500</small>
        </form>
      </div>
    </section>}
  </div>;
}
