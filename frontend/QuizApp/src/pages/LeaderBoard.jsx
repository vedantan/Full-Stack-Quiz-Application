import React, { useContext, useEffect, useState } from 'react'
import { useNavigate } from "react-router-dom";
import { getLeaderBoard, getQuizList, apiErrorMessage } from '../services/QuizApi';
import { AuthContext } from "../context/AuthContext";
import { notify } from "../utils/Toast";
import Dropdown from "../components/Dropdown";
import Pager from "../components/Pager";

const MEDALS = { 1: "🥇", 2: "🥈", 3: "🥉" };
const PAGE_SIZE = 10;

function LeaderBoard() {

    const navigate = useNavigate();
    const { user } = useContext(AuthContext);
    const me = user?.sub;

    const [quizId, setQuizId] = useState(""); // "" = overall
    const [quizOptions, setQuizOptions] = useState([]);
    const [pageNo, setPageNo] = useState(0);
    const [data, setData] = useState(null); // { page, me, quizId }
    // which request the shown data (or error) belongs to; loading = it is not the current one
    const requestKey = `${quizId}|${pageNo}`;
    const [loadedKey, setLoadedKey] = useState(null);
    const loading = loadedKey !== requestKey;

    // quizzes for the "which leaderboard" selector
    useEffect(() => {
        getQuizList({ page: 0, size: 100 })
            .then((p) => setQuizOptions(p.content.map((q) => ({ value: String(q.id), label: q.title || `Quiz #${q.id}` }))))
            .catch(() => setQuizOptions([]));
    }, []);

    useEffect(() => {
        let cancelled = false;
        const key = `${quizId}|${pageNo}`;
        getLeaderBoard({ quizId, page: pageNo, size: PAGE_SIZE })
            .then((d) => { if (!cancelled) setData(d); })
            .catch((error) => { if (!cancelled) notify.error(apiErrorMessage(error, "Failed to fetch leaderboard")); })
            .finally(() => { if (!cancelled) setLoadedKey(key); });
        return () => { cancelled = true; };
    }, [quizId, pageNo]);

    const entries = data?.page?.content || [];
    const myEntry = data?.me;
    const players = data?.page?.totalElements ?? 0;

    return (
        <div style={{ padding: "20px", maxWidth: "800px", margin: "0 auto" }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: "12px" }}>
                <h2>🏆 LeaderBoard</h2>
                <Dropdown
                    options={quizOptions}
                    value={quizId}
                    onChange={(value) => { setQuizId(value); setPageNo(0); }}
                    caption="Leaderboard"
                    placeholder="Overall (best score per quiz)"
                    width={260}
                />
            </div>
            <div style={{ fontSize: "13px", color: "#666" }}>
                {quizId
                    ? "Best score of each player in this quiz."
                    : "Sum of each player's best score per quiz. Replaying a quiz only counts if you beat your own score."}
            </div>

            {/* ---- my rank ---- */}
            {data && me && (
                <div style={myCard}>
                    {myEntry && myEntry.attempts > 0 ? (
                        <>
                            <div>
                                <div style={{ fontSize: "13px", opacity: 0.8 }}>Your rank</div>
                                <div style={{ fontSize: "32px", fontWeight: "bold" }}>#{myEntry.rank}</div>
                                <div style={{ fontSize: "13px", opacity: 0.8 }}>of {players} players</div>
                            </div>
                            <div style={{ textAlign: "right" }}>
                                <div style={{ fontSize: "24px", fontWeight: "bold" }}>{myEntry.score} pts</div>
                                <div style={{ fontSize: "13px", opacity: 0.8 }}>
                                    {myEntry.score}/{myEntry.totalQuestions} correct
                                    {!quizId && ` · ${myEntry.quizzesPlayed} ${myEntry.quizzesPlayed === 1 ? "quiz" : "quizzes"}`}
                                    {` · ${myEntry.attempts} ${myEntry.attempts === 1 ? "attempt" : "attempts"}`}
                                </div>
                            </div>
                        </>
                    ) : (
                        <>
                            <div>{quizId ? "You haven't played this quiz yet." : "You haven't played a quiz yet. Play one to get on the board!"}</div>
                            <button style={playBtn} onClick={() => navigate("/quiz")}>Play a Quiz</button>
                        </>
                    )}
                </div>
            )}

            {loading && !data ? (
                <p>Loading...</p>
            ) : entries.length === 0 ? (
                <p>No players yet</p>
            ) : (
                <div style={{ marginTop: "20px", display: "flex", flexDirection: "column", gap: "12px", opacity: loading ? 0.5 : 1 }}>

                    {entries.map((entry) => {
                        const isMe = entry.username === me;
                        return (
                            <div
                                key={entry.username}
                                style={{
                                    display: "flex",
                                    justifyContent: "space-between",
                                    alignItems: "center",
                                    padding: "15px 20px",
                                    borderRadius: "10px",
                                    boxShadow: "0 2px 8px rgba(0,0,0,0.1)",
                                    background: isMe ? "#fff7e6" : entry.rank <= 3 && entry.attempts > 0 ? "#e6f7ff" : "#fff",
                                    border: isMe ? "2px solid #fa8c16" : "2px solid transparent"
                                }}
                            >
                                <div style={{ fontWeight: "bold", fontSize: "18px", width: "70px" }}>
                                    {entry.attempts > 0 && MEDALS[entry.rank] ? MEDALS[entry.rank] : ""} #{entry.rank}
                                </div>

                                <div style={{ flex: 1, textAlign: "center", fontSize: "16px" }}>
                                    {entry.username}{isMe ? " (you)" : ""}
                                    <div style={{ fontSize: "12px", color: "#888" }}>
                                        {entry.attempts > 0
                                            ? `${entry.score}/${entry.totalQuestions} correct` +
                                              (quizId ? "" : ` · ${entry.quizzesPlayed} ${entry.quizzesPlayed === 1 ? "quiz" : "quizzes"}`) +
                                              ` · ${entry.attempts} ${entry.attempts === 1 ? "attempt" : "attempts"}`
                                            : "not played yet"}
                                    </div>
                                </div>

                                <div style={{ fontWeight: "bold", width: "70px", textAlign: "right" }}>
                                    {entry.score} pts
                                </div>
                            </div>
                        );
                    })}

                </div>
            )}

            <Pager page={data?.page} onChange={setPageNo} label="players" />
        </div>
    )
}

const myCard = {
    display: "flex",
    justifyContent: "space-between",
    alignItems: "center",
    gap: "16px",
    padding: "20px 24px",
    borderRadius: "12px",
    color: "white",
    background: "linear-gradient(135deg, #1e3a8a 0%, #2563eb 100%)",
    marginTop: "16px"
};

const playBtn = {
    padding: "8px 16px",
    borderRadius: "8px",
    border: "none",
    cursor: "pointer",
    fontWeight: 600
};

export default LeaderBoard;
