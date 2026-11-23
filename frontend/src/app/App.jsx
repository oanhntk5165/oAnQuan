/**
 * Thành phần điều phối toàn bộ ứng dụng: quản lý phiên đăng nhập, trang đang mở,
 * trạng thái ván local/online và chuyển dữ liệu từ máy chủ tới từng màn hình.
 */
import { useCallback, useEffect, useState } from "react";
import AuthScreen from "../features/auth/AuthScreen.jsx";
import { PlayerDashboard, Toast } from "../shared/components/AppChrome.jsx";
import GameScreen from "../features/game/components/GameScreen.jsx";
import Lobby from "../features/Lobby.jsx";
import CommunityChat from "../features/CommunityChat.jsx";
import GuidePage from "./pages/GuidePage.jsx";
import HistoryPage from "./pages/HistoryPage.jsx";
import LeaderboardPage from "./pages/LeaderboardPage.jsx";
import ProfilePage from "./pages/ProfilePage.jsx";
import { WS_URL } from "../config/config.js";
import useGameClient from "../websocket/useGameClient.js";
import {
  createLocalGame,
  passLocalTurn,
  playLocalMove,
  timeoutLocalTurn,
} from "../features/game/logic/localGame.js";

export default function App() {
  // Trạng thái điều phối đăng nhập, trang hiện tại và ván local; dữ liệu online do useGameClient quản lý.
  const [notice, setNotice] = useState("");
  const [activePage, setActivePage] = useState("home");
  const [localBoard, setLocalBoard] = useState(null);
  const [localSeries, setLocalSeries] = useState([0, 0, 0]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [matchHistory, setMatchHistory] = useState([]);
  const [modeStats, setModeStats] = useState({});
  const [lobbyPanelOpen, setLobbyPanelOpen] = useState(false);

  // Giữ một thông báo trên màn hình; mỗi thông báo mới sẽ đặt lại thời gian tự ẩn.
  const addNotice = useCallback((message) => {
    setNotice(message);
    window.clearTimeout(addNotice.timeout);
    addNotice.timeout = window.setTimeout(() => setNotice(""), 3800);
  }, []);

  const game = useGameClient(addNotice);
  const hasActiveGame = Boolean(game.board || localBoard);

  // Chỉ tải dữ liệu trang khi trang đó được mở và phiên đăng nhập đã sẵn sàng.
  useEffect(() => {
    if (activePage !== "leaderboard" || !game.auth) return;
    game.act("leaderboard", { limit: 100 }).then((result) => {
      if (result?.players) setLeaderboard(result.players);
    });
  }, [activePage, game.auth, game.act]);

  useEffect(() => {
    if (activePage !== "profile" || !game.auth) return;
    game.act("match_stats").then((result) => {
      if (result?.modes) {
        setModeStats(Object.fromEntries(result.modes.map((item) => [item.mode, item])));
      }
    });
  }, [activePage, game.auth, game.act]);

  useEffect(() => {
    if (activePage !== "history" || !game.auth) return;
    game.act("history", { limit: 100 }).then((result) => {
      if (result?.matches) setMatchHistory(result.matches);
    });
  }, [activePage, game.auth, game.act]);

  // Chuyển action của GameScreen thành cập nhật thuần cho ván chơi trên cùng thiết bị.
  const handleLocalAction = useCallback((action, fields = {}) => {
    if (!localBoard || localBoard.gameOver) return;
    const next = action === "move"
      ? playLocalMove(localBoard, Number(fields.position), fields.direction)
      : action === "pass"
        ? passLocalTurn(localBoard)
        : action === "local_timeout"
          ? timeoutLocalTurn(localBoard)
          : localBoard;
    if (next === localBoard) return;
    if (!localBoard.gameOver && next.gameOver) {
      const updated = [...localSeries];
      if (next.winner === 0 || next.winner === 1) updated[next.winner] += 1;
      else updated[2] += 1;
      next.series = updated;
      setLocalSeries(updated);
    }
    setLocalBoard(next);
  }, [localBoard, localSeries]);

  function signOut() {
    game.signOut();
    setActivePage("home");
  }

  // Chọn màn hình theo trang; trang chủ thay Lobby bằng bàn cờ khi đã có ván.
  function renderPage() {
    if (activePage === "home") {
      if (game.board || localBoard) {
        return (
          <GameScreen
            auth={game.auth}
            board={localBoard || game.board}
            rematchStatus={game.rematchStatus}
            onExitRanked={() => game.act("exit_match")}
            onExitBot={game.clearFinishedGame}
            onAction={localBoard ? handleLocalAction : game.act}
            onRematch={() => {
              if (localBoard) {
                setLocalBoard(createLocalGame(
                  localBoard.playerNames,
                  localBoard.startingPlayer,
                  localSeries,
                ));
              } else if (game.board?.mode === "BOT") {
                void game.act("create_bot", { goFirst: true });
              }
            }}
            onExitLocal={() => {
              setLocalBoard(null);
              setLocalSeries([0, 0, 0]);
            }}
          />
        );
      }
      return (
        <Lobby
          auth={game.auth}
          onPanelChange={setLobbyPanelOpen}
          queueing={game.queueing}
          roomPlayers={game.roomPlayers}
          onAction={game.act}
          onCancelRoom={game.cancelRoom}
          onStartLocal={(names, turn) => {
            setLocalSeries([0, 0, 0]);
            setLocalBoard(createLocalGame(names, turn));
          }}
        />
      );
    }
    if (activePage === "profile") {
      return <ProfilePage auth={game.auth} modeStats={modeStats} />;
    }
    if (activePage === "history") {
      return <HistoryPage matches={matchHistory} onBack={() => setActivePage("home")} />;
    }
    if (activePage === "leaderboard") {
      return (
        <LeaderboardPage
          players={leaderboard}
          currentUsername={game.auth.username}
          onBack={() => setActivePage("home")}
        />
      );
    }
    if (activePage === "guide") {
      return <GuidePage onBack={() => setActivePage("home")} />;
    }
    return null;
  }

  return (
    <main className={`app-shell ${!game.auth ? "app-shell-auth" : ""} ${game.auth && !hasActiveGame ? "app-shell-menu" : ""} ${game.auth && activePage === "home" && !hasActiveGame ? "app-shell-fixed" : ""} ${game.auth && !hasActiveGame && ["history", "leaderboard", "guide"].includes(activePage) ? "app-shell-scrollable" : ""} ${hasActiveGame ? "app-shell-game" : ""}`}>
      {!game.auth ? (
        <>
          <header className="auth-brand"><img src="/images/logo.svg" alt="Ô ăn quan" /></header>
          <section className="page-content signed-out">
            <AuthScreen
              connected={game.connected}
              connectionIssue={game.connectionIssue}
              wsUrl={WS_URL}
              onAuthenticate={game.authenticate}
            />
          </section>
        </>
      ) : (
        <>
          {!hasActiveGame && (
            <header className="menu-header">
              <button
                className="menu-brand"
                onClick={() => setActivePage("home")}
                aria-label="Ô ăn quan - Trang chủ"
              >
                <img src="/images/logo.svg" alt="Ô ăn quan" />
              </button>
              <PlayerDashboard
                auth={game.auth}
                activePage={activePage}
                onlineCount={game.onlineCount}
                onNavigate={setActivePage}
                onSignOut={signOut}
              />
            </header>
          )}
          <div className="authenticated-layout">
            <section className="page-content signed-in">{renderPage()}</section>
          </div>
          <CommunityChat
            key={game.auth.userId}
            auth={game.auth}
            connected={game.connected}
            onlineCount={game.onlineCount}
            events={game.communityMessages}
            request={game.communityRequest}
            visible={activePage === "home" && !hasActiveGame && !lobbyPanelOpen}
          />
        </>
      )}
      <Toast message={notice} onDismiss={() => setNotice("")} />
    </main>
  );
}
