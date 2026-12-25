import React, { useContext, useEffect, useMemo, useState } from "react";
import {
  Container,
  Card,
  CardContent,
  Typography,
  Box,
  Stack,
  Divider,
  Button as MuiButton,
} from "@mui/material";
import PersonIcon from "@mui/icons-material/Person";
import LogoutIcon from "@mui/icons-material/Logout";
import ContentCopyIcon from "@mui/icons-material/ContentCopy";
import { useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";

import { AuthContext } from "../context/AuthContext";
import { notify } from "../utils/Toast";
import { getMyResults, getResultReview, apiErrorMessage } from "../services/QuizApi";
import Pager from "../components/Pager";
import AnswerReview from "../components/AnswerReview";
import { Dialog, DialogTitle, DialogContent, DialogActions, CircularProgress } from "@mui/material";

const HISTORY_PAGE_SIZE = 5;

function formatDateTime(epochSeconds) {
  if (!epochSeconds) return "-";
  const d = new Date(epochSeconds * 1000);
  return d.toLocaleString();
}

function Profile() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const { user, token, logout } = useContext(AuthContext);

  const expText = useMemo(() => formatDateTime(user?.exp), [user?.exp]);

  // paged attempt history: { content, page, totalPages, totalElements }
  const [historyPage, setHistoryPage] = useState(null);
  const [historyPageNo, setHistoryPageNo] = useState(0);
  const [loadingResults, setLoadingResults] = useState(true);
  const results = historyPage?.content || [];

  useEffect(() => {
    if (!token) return;
    let cancelled = false;
    setLoadingResults(true);
    getMyResults(historyPageNo, HISTORY_PAGE_SIZE)
      .then((p) => { if (!cancelled) setHistoryPage(p); })
      .catch((error) => { if (!cancelled) notify.error(apiErrorMessage(error, "Could not load your quiz history")); })
      .finally(() => { if (!cancelled) setLoadingResults(false); });
    return () => { cancelled = true; };
  }, [token, historyPageNo]);

  // review dialog for one attempt
  const [review, setReview] = useState(null); // SubmitResultDto with review
  const [reviewLoading, setReviewLoading] = useState(false);

  const openReview = async (resultId) => {
    setReviewLoading(true);
    setReview({ loading: true });
    try {
      setReview(await getResultReview(resultId));
    } catch (error) {
      setReview(null);
      notify.error(apiErrorMessage(error, "Could not load the review"));
    } finally {
      setReviewLoading(false);
    }
  };

  const handleLogout = () => {
    logout();
    notify.success("Logged out");
    navigate("/login");
  };

  const handleCopyToken = async () => {
    try {
      if (!token) return;
      await navigator.clipboard.writeText(token);
      notify.success("Token copied");
    } catch {
      notify.error("Could not copy token");
    }
  };

  return (
    <Container maxWidth="md" sx={{ mt: 5 }}>
      <Card
        elevation={6}
        sx={{
          borderRadius: 3,
          background:
            "linear-gradient(180deg, rgba(255,255,255,0.92) 0%, rgba(248,250,252,1) 100%)",
        }}
      >
        <CardContent>
          <Stack direction="row" spacing={2} alignItems="center">
            <Box
              sx={{
                width: 44,
                height: 44,
                borderRadius: "12px",
                display: "grid",
                placeItems: "center",
                bgcolor: "rgba(37, 99, 235, 0.12)",
                color: "#2563eb",
              }}
            >
              <PersonIcon />
            </Box>

            <Box sx={{ flex: 1 }}>
              <Typography variant="h5" fontWeight={700}>
                {t("navbar.profile")}
              </Typography>
              <Typography variant="body2" color="text.secondary">
                View your account details and session information
              </Typography>
            </Box>

            <MuiButton
              variant="contained"
              color="error"
              startIcon={<LogoutIcon />}
              onClick={handleLogout}
            >
              Logout
            </MuiButton>
          </Stack>

          <Divider sx={{ my: 3 }} />

          <Box
            sx={{
              display: "grid",
              gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" },
              gap: 2,
            }}
          >
            <Card variant="outlined" sx={{ borderRadius: 2 }}>
              <CardContent>
                <Typography variant="overline" color="text.secondary">
                  Username
                </Typography>
                <Typography variant="h6" fontWeight={700} sx={{ mt: 0.5 }}>
                  {user?.sub || "-"}
                </Typography>
              </CardContent>
            </Card>

            <Card variant="outlined" sx={{ borderRadius: 2 }}>
              <CardContent>
                <Typography variant="overline" color="text.secondary">
                  Role
                </Typography>
                <Typography variant="h6" fontWeight={700} sx={{ mt: 0.5 }}>
                  {user?.role || "-"}
                </Typography>
              </CardContent>
            </Card>

            <Card variant="outlined" sx={{ borderRadius: 2 }}>
              <CardContent>
                <Typography variant="overline" color="text.secondary">
                  Token expires at
                </Typography>
                <Typography variant="h6" fontWeight={700} sx={{ mt: 0.5 }}>
                  {expText}
                </Typography>
              </CardContent>
            </Card>

            <Card variant="outlined" sx={{ borderRadius: 2 }}>
              <CardContent>
                <Typography variant="overline" color="text.secondary">
                  Session
                </Typography>
                <Typography variant="h6" fontWeight={700} sx={{ mt: 0.5 }}>
                  {token ? "Active" : "Not logged in"}
                </Typography>
                <Stack direction="row" spacing={1} sx={{ mt: 1.5 }}>
                  <MuiButton
                    variant="outlined"
                    size="small"
                    startIcon={<ContentCopyIcon />}
                    onClick={handleCopyToken}
                    disabled={!token}
                  >
                    Copy token
                  </MuiButton>
                  <MuiButton
                    variant="text"
                    size="small"
                    onClick={() => navigate("/")}
                  >
                    Go home
                  </MuiButton>
                </Stack>
              </CardContent>
            </Card>
          </Box>

          {/* ---------------- quiz history ---------------- */}
          <Divider sx={{ my: 3 }} />
          <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
            <Typography variant="h6" fontWeight={700}>My Quiz History</Typography>
            {historyPage && historyPage.totalElements > 0 && (
              <Typography variant="body2" color="text.secondary">
                {historyPage.totalElements} {historyPage.totalElements === 1 ? "attempt" : "attempts"}
              </Typography>
            )}
          </Stack>

          {loadingResults && !historyPage ? (
            <Typography color="text.secondary">Loading...</Typography>
          ) : results.length === 0 ? (
            <Stack direction="row" spacing={2} alignItems="center">
              <Typography color="text.secondary">You haven't played any quiz yet.</Typography>
              <MuiButton variant="contained" size="small" onClick={() => navigate("/quiz")}>Play a Quiz</MuiButton>
            </Stack>
          ) : (
            <Stack spacing={1.5} sx={{ opacity: loadingResults ? 0.5 : 1 }}>
              {results.map((r) => (
                <Card key={r.resultId} variant="outlined" sx={{ borderRadius: 2 }}>
                  <CardContent sx={{ display: "flex", justifyContent: "space-between", alignItems: "center", py: "12px !important" }}>
                    <Box>
                      <Typography fontWeight={600}>{r.quizTitle || `Quiz #${r.quizId}`}</Typography>
                      <Typography variant="body2" color="text.secondary">
                        {r.submittedAt ? new Date(r.submittedAt).toLocaleString() : "-"}
                      </Typography>
                    </Box>
                    <Stack direction="row" spacing={2} alignItems="center">
                      <Typography variant="h6" fontWeight={700}>
                        {r.score} / {r.total}
                      </Typography>
                      <MuiButton variant="outlined" size="small" onClick={() => openReview(r.resultId)}>
                        Review
                      </MuiButton>
                    </Stack>
                  </CardContent>
                </Card>
              ))}
            </Stack>
          )}
          <Pager page={historyPage} onChange={setHistoryPageNo} label="attempts" />

          <Dialog open={!!review} onClose={() => setReview(null)} maxWidth="md" fullWidth>
            <DialogTitle>
              {review && !review.loading
                ? `${review.quizTitle || "Quiz #" + review.quizId} · ${review.score} / ${review.total}`
                : "Loading review..."}
            </DialogTitle>
            <DialogContent dividers>
              {reviewLoading || review?.loading ? (
                <CircularProgress />
              ) : (
                review && <AnswerReview review={review.review} />
              )}
            </DialogContent>
            <DialogActions>
              <MuiButton onClick={() => setReview(null)}>Close</MuiButton>
            </DialogActions>
          </Dialog>
        </CardContent>
      </Card>
    </Container>
  );
}

export default Profile;
