import React, { useContext, useEffect, useRef, useState } from "react";
import { generateIdempotencyKey } from "../services/idempotency";
import { AuthContext } from "../context/AuthContext";
import { isAdmin } from "../utils/roles";
import {
  Container,
  Card,
  CardContent,
  CardActionArea,
  Typography,
  Box,
  Radio,
  RadioGroup,
  FormControlLabel,
  LinearProgress,
  CircularProgress,
  Chip,
  Stack,
} from "@mui/material";
import { useNavigate } from "react-router-dom";
import Button from "../components/Button";
import Input from "../components/Input";
import { createQuiz, getQuiz, getQuizList, getQuizCategories, submitQuiz, apiErrorMessage } from "../services/QuizApi";
import { getCategories } from "../services/QuestionApi";
import Dropdown from "../components/Dropdown";
import Pager from "../components/Pager";
import AnswerReview from "../components/AnswerReview";

const PAGE_SIZE = 8;
import { notify } from "../utils/Toast";

// Screens: menu -> choose -> play -> result   (and menu -> create)
function Quiz() {
  const navigate = useNavigate();
  const { user } = useContext(AuthContext);
  const admin = isAdmin(user);
  const [mode, setMode] = useState("menu");

  // create
  const [form, setForm] = useState({ title: "", categoryName: "", numQuestion: "" });
  const [creating, setCreating] = useState(false);

  // choose
  const [quizPage, setQuizPage] = useState(null); // { content, page, totalPages, totalElements }
  const [quizPageNo, setQuizPageNo] = useState(0);
  const [quizCategory, setQuizCategory] = useState("");
  const [quizCategories, setQuizCategories] = useState([]);
  const [questionCategories, setQuestionCategories] = useState([]);
  const [loadingList, setLoadingList] = useState(false);

  // play
  const [activeQuiz, setActiveQuiz] = useState(null); // { id, title }
  const [questions, setQuestions] = useState([]);
  const [answers, setAnswers] = useState({}); // { questionId: optionText }
  const [loadingQuiz, setLoadingQuiz] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  // result
  const [result, setResult] = useState(null);
  const attemptKey = useRef(null);

  // quiz list: one page, optionally of one category
  useEffect(() => {
    if (mode !== "choose") return;
    let cancelled = false;
    setLoadingList(true);
    getQuizList({ category: quizCategory, page: quizPageNo, size: PAGE_SIZE })
      .then((p) => { if (!cancelled) setQuizPage(p); })
      .catch((error) => { if (!cancelled) notify.error(apiErrorMessage(error, "Could not load quizzes")); })
      .finally(() => { if (!cancelled) setLoadingList(false); });
    return () => { cancelled = true; };
  }, [mode, quizCategory, quizPageNo]);

  // categories for the filter (quizzes) and for the create form (questions)
  useEffect(() => {
    if (mode === "choose") {
      getQuizCategories().then(setQuizCategories).catch(() => setQuizCategories([]));
    }
    if (mode === "create") {
      getCategories().then(setQuestionCategories).catch(() => setQuestionCategories([]));
    }
  }, [mode]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm({ ...form, [name]: value });
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    setCreating(true);
    try {
      const requested = Number(form.numQuestion);
      const quiz = await createQuiz({ ...form, numQuestion: requested });
      const got = quiz.questionsIds?.length ?? 0;
      if (got < requested) {
        notify.warning(`Only ${got} questions exist in "${form.categoryName}", so the quiz has ${got} instead of ${requested}.`);
      } else {
        notify.success(`Quiz "${quiz.title}" created with ${got} questions`);
      }
      setForm({ title: "", categoryName: "", numQuestion: "" });
      setQuizCategory("");
      setQuizPageNo(0);
      setMode("choose");
    } catch (error) {
      notify.error(apiErrorMessage(error, "Error creating quiz"));
    } finally {
      setCreating(false);
    }
  };

  const startQuiz = async (quiz) => {
    setLoadingQuiz(true);
    try {
      const qs = await getQuiz(quiz.id);
      if (!qs || qs.length === 0) {
        notify.warning("This quiz has no questions");
        return;
      }
      setActiveQuiz(quiz);
      setQuestions(qs);
      setAnswers({});
      setResult(null);
      attemptKey.current = generateIdempotencyKey(); // new attempt -> new key
      setMode("play");
    } catch (error) {
      notify.error(apiErrorMessage(error, "Error loading quiz"));
    } finally {
      setLoadingQuiz(false);
    }
  };

  const answeredCount = Object.keys(answers).length;

  const handleSubmitQuiz = async () => {
    if (submitting) return;
    if (answeredCount < questions.length) {
      const ok = window.confirm(
        `You answered ${answeredCount} of ${questions.length} questions. Unanswered questions score 0. Submit anyway?`
      );
      if (!ok) return;
    }
    setSubmitting(true);
    try {
      // same key for every try of this attempt: the server saves it only once
      const res = await submitQuiz(activeQuiz.id, answers, attemptKey.current);
      setResult(res);
      setMode("result");
    } catch (error) {
      notify.error(apiErrorMessage(error, "Error submitting quiz"));
    } finally {
      setSubmitting(false);
    }
  };

  const title = {
    menu: "Quiz Page",
    create: "Create Quiz",
    choose: "Choose a Quiz",
    play: activeQuiz?.title || "Quiz",
    result: "Your Result",
  }[mode];

  return (
    <Container maxWidth={mode === "play" || mode === "result" ? "md" : "sm"}>
      <Card elevation={6} sx={{ mt: 6, mb: 6, borderRadius: 3, backgroundColor: "#f9fafb", textAlign: "center" }}>
        <CardContent>
          <Typography variant="h5" fontWeight="bold" sx={{ mb: 4 }}>
            {title}
          </Typography>

          {/* ---------------- menu ---------------- */}
          {mode === "menu" && (
            <Box sx={{ display: "flex", justifyContent: "center", gap: 3 }}>
              <Button caption="Play a Quiz" variant="contained" height={40} width={150} onClick={() => setMode("choose")} />
              {admin && (
                <Button caption="Create Quiz" variant="outlined" height={40} width={150} onClick={() => setMode("create")} />
              )}
            </Box>
          )}

          {/* ---------------- create ---------------- */}
          {mode === "create" && admin && (
            <form onSubmit={(e) => {
              if (!form.categoryName) { e.preventDefault(); notify.warning("Please choose a category"); return; }
              handleCreate(e);
            }}>
              <Input name="title" value={form.title} onChange={handleChange} caption="Quiz Title" required={true} />
              <Box sx={{ display: "flex", justifyContent: "center", mb: 2 }}>
                <Dropdown
                  options={questionCategories}
                  value={form.categoryName}
                  onChange={(value) => setForm({ ...form, categoryName: value })}
                  caption="Category"
                  width={250}
                />
              </Box>
              {questionCategories.length === 0 && (
                <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
                  No categories yet. Add questions first.
                </Typography>
              )}
              <Input name="numQuestion" type="number" value={form.numQuestion} onChange={handleChange} caption="Number of Questions" required={true} />

              <Box sx={{ display: "flex", justifyContent: "center", gap: 3 }}>
                <Button type="submit" caption={creating ? "Creating..." : "Submit"} variant="contained" height={40} width={150} />
                <Button caption="Cancel" variant="outlined" height={40} width={150} onClick={() => setMode("menu")} />
              </Box>
            </form>
          )}

          {/* ---------------- choose ---------------- */}
          {mode === "choose" && (
            <>
              <Box sx={{ display: "flex", justifyContent: "center", mb: 3 }}>
                <Dropdown
                  options={quizCategories}
                  value={quizCategory}
                  onChange={(value) => { setQuizCategory(value); setQuizPageNo(0); }}
                  caption="Category"
                  placeholder="All categories"
                  width={220}
                />
              </Box>
              {(loadingList && !quizPage) || loadingQuiz ? (
                <CircularProgress />
              ) : !quizPage || quizPage.content.length === 0 ? (
                <Typography color="text.secondary">
                  {quizCategory ? `No quizzes in ${quizCategory}.` : "No quizzes yet."}
                </Typography>
              ) : (
                <Stack spacing={2} sx={{ textAlign: "left", opacity: loadingList ? 0.5 : 1 }}>
                  {quizPage.content.map((q) => (
                    <Card key={q.id} variant="outlined" sx={{ borderRadius: 2 }}>
                      <CardActionArea onClick={() => startQuiz(q)} disabled={q.questionCount === 0}>
                        <CardContent sx={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                          <Box>
                            <Typography variant="h6">{q.title || `Quiz #${q.id}`}</Typography>
                            <Typography variant="body2" color="text.secondary">
                              Quiz #{q.id}{q.createdAt ? ` · ${new Date(q.createdAt).toLocaleDateString()}` : ""}
                            </Typography>
                            {q.category && <Chip label={q.category} size="small" variant="outlined" sx={{ mt: 0.5 }} />}
                          </Box>
                          <Chip label={`${q.questionCount} questions`} color="primary" size="small" />
                        </CardContent>
                      </CardActionArea>
                    </Card>
                  ))}
                </Stack>
              )}
              <Pager page={quizPage} onChange={setQuizPageNo} label="quizzes" />
              <Box sx={{ mt: 3 }}>
                <Button caption="Back" variant="outlined" height={40} width={150} onClick={() => setMode("menu")} />
              </Box>
            </>
          )}

          {/* ---------------- play ---------------- */}
          {mode === "play" && (
            <>
              <Box sx={{ mb: 3 }}>
                <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
                  Answered {answeredCount} of {questions.length}
                </Typography>
                <LinearProgress variant="determinate" value={(answeredCount / questions.length) * 100} />
              </Box>

              <Box sx={{ textAlign: "left" }}>
                {questions.map((q, index) => (
                  <Card key={q.id} sx={{ mb: 2, p: 2 }}>
                    <Typography variant="h6">
                      {index + 1}. {q.questionTitle}
                    </Typography>
                    <RadioGroup
                      sx={{ ml: 2, mt: 1 }}
                      value={answers[q.id] ?? ""}
                      onChange={(e) => setAnswers({ ...answers, [q.id]: e.target.value })}
                    >
                      {[q.option1, q.option2, q.option3, q.option4]
                        .filter((opt) => opt !== null && opt !== undefined && opt !== "")
                        .map((opt, i) => (
                          <FormControlLabel
                            key={i}
                            value={opt}
                            control={<Radio />}
                            label={`${String.fromCharCode(65 + i)}. ${opt}`}
                          />
                        ))}
                    </RadioGroup>
                  </Card>
                ))}
              </Box>

              <Box sx={{ display: "flex", justifyContent: "center", gap: 3, mt: 3 }}>
                <Button
                  caption={submitting ? "Submitting..." : "Submit Quiz"}
                  variant="contained"
                  height={40}
                  width={170}
                  onClick={submitting ? undefined : handleSubmitQuiz}
                />
                <Button
                  caption="Quit"
                  variant="outlined"
                  height={40}
                  width={150}
                  onClick={() => {
                    if (answeredCount === 0 || window.confirm("Quit this quiz? Your answers will be lost.")) {
                      setMode("choose");
                    }
                  }}
                />
              </Box>
            </>
          )}

          {/* ---------------- result ---------------- */}
          {mode === "result" && result && (
            <>
              <Typography variant="subtitle1" color="text.secondary">
                {result.quizTitle}
              </Typography>
              <Typography variant="h2" fontWeight="bold" sx={{ my: 2 }}>
                {result.score} / {result.total}
              </Typography>
              <Typography sx={{ mb: 4 }}>
                {result.total > 0 ? Math.round((result.score / result.total) * 100) : 0}% correct
              </Typography>

              <Box sx={{ display: "flex", justifyContent: "center", gap: 2, flexWrap: "wrap", mb: 4 }}>
                <Button caption="View Leaderboard" variant="contained" height={40} width={170} onClick={() => navigate("/leaderboard")} />
                <Button caption="Play Another" variant="outlined" height={40} width={150} onClick={() => setMode("choose")} />
                <Button caption="Retry This Quiz" variant="outlined" height={40} width={150} onClick={() => startQuiz(activeQuiz)} />
              </Box>

              <Typography variant="h6" fontWeight={700} sx={{ mb: 2, textAlign: "left" }}>
                Review your answers
              </Typography>
              <AnswerReview review={result.review} />
            </>
          )}
        </CardContent>
      </Card>
    </Container>
  );
}

export default Quiz;
