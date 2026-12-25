import React, { useEffect, useState } from "react";

import {
    Container,
    Typography,
    Card,
    CardContent,
    Grid,
    Divider,
    Chip,
    Box,
    CircularProgress
} from "@mui/material";

import Dropdown from "../components/Dropdown";
import Pager from "../components/Pager";
import {
    getQuestionsByCategory,
    getAllQuestions,
    getCategories,
    generateQuestionListForQuiz,
    getQuestionsFromIds
} from "../services/QuestionApi";
import { apiErrorMessage } from "../services/QuizApi";
import { notify } from "../utils/Toast";

const PAGE_SIZE = 10;

function Question() {

    const [categories, setCategories] = useState([]);
    const [category, setCategory] = useState("");

    // current page of the question bank: { content, page, totalPages, totalElements }
    const [page, setPage] = useState(null);
    const [pageNo, setPageNo] = useState(0);
    const [loading, setLoading] = useState(true);

    const [noOfQuestion, setNoOfQuestion] = useState(5);
    const [quizQuestions, setQuizQuestions] = useState([]);

    // categories come from the questions that exist
    useEffect(() => {
        getCategories()
            .then(setCategories)
            .catch((error) => notify.error(apiErrorMessage(error, "Could not load categories")));
    }, []);

    // one page of questions, all or of the chosen category
    useEffect(() => {
        let cancelled = false;
        const load = async () => {
            setLoading(true);
            try {
                const response = category
                    ? await getQuestionsByCategory(category, pageNo, PAGE_SIZE)
                    : await getAllQuestions(pageNo, PAGE_SIZE);
                if (!cancelled) setPage(response.data);
            } catch (error) {
                if (!cancelled) notify.error(apiErrorMessage(error, "Error fetching questions"));
            } finally {
                if (!cancelled) setLoading(false);
            }
        };
        load();
        return () => { cancelled = true; };
    }, [category, pageNo]);

    const changeCategory = (value) => {
        setCategory(value);
        setPageNo(0);
        setQuizQuestions([]);
    };

    // preview of a random quiz: ids from /generate, then the questions
    const generateQuiz = async () => {
        if (!category) {
            notify.warning("Please select category");
            return;
        }
        try {
            const ids = (await generateQuestionListForQuiz(category, noOfQuestion)).data;
            if (!ids || ids.length === 0) {
                notify.warning(`No questions in ${category}`);
                return;
            }
            const questions = (await getQuestionsFromIds(ids)).data;
            setQuizQuestions(questions);
            notify.success(`Preview of ${questions.length} random questions`);
        } catch (error) {
            notify.error(apiErrorMessage(error, "Error generating quiz"));
        }
    };

    const questionCard = (q, showCategory) => (
        <Card
            elevation={2}
            sx={{
                borderRadius: 3,
                width: "100%",
                "&:hover": { transform: "scale(1.01)", transition: "0.2s" }
            }}
        >
            <CardContent>
                <Typography variant="h6" fontWeight="600" gutterBottom>
                    {q.questionTitle}
                </Typography>

                <Divider sx={{ mb: 2 }} />

                {[q.option1, q.option2, q.option3, q.option4].map((opt, i) => (
                    <Typography
                        key={i}
                        sx={q.rightAnswer && opt === q.rightAnswer ? { color: "#15803d", fontWeight: 600 } : {}}
                    >
                        • {opt}{q.rightAnswer && opt === q.rightAnswer ? "  ✓" : ""}
                    </Typography>
                ))}

                {showCategory && (
                    <Box sx={{ mt: 2, display: "flex", gap: 1 }}>
                        <Chip label={q.category || "General"} color="primary" size="small" />
                        {q.difficultylevel && <Chip label={q.difficultylevel} size="small" variant="outlined" />}
                    </Box>
                )}
            </CardContent>
        </Card>
    );

    return (

        <Container maxWidth="md" sx={{ mt: 5, mb: 5 }}>

            <Typography variant="h4" fontWeight="bold" gutterBottom>
                Question Bank
            </Typography>

            <Typography variant="body1" sx={{ mb: 3, color: "gray" }}>
                Browse all questions or filter by category
            </Typography>

            <Box sx={{ mb: 2, display: "flex", alignItems: "center", gap: 2, flexWrap: "wrap" }}>

                <Dropdown
                    options={categories}
                    value={category}
                    onChange={changeCategory}
                    caption="Category"
                    placeholder="All categories"
                    width={200}
                    height={40}
                />

                <label>
                    Number of questions:{" "}
                    <input
                        type="number"
                        min={1}
                        max={50}
                        value={noOfQuestion}
                        onChange={(e) => setNoOfQuestion(Math.min(50, Math.max(1, Number(e.target.value) || 1)))}
                        style={{ width: "70px", height: "32px" }}
                    />
                </label>

                <button onClick={generateQuiz}>Preview Random Quiz</button>
                {quizQuestions.length > 0 && (
                    <button onClick={() => setQuizQuestions([])}>Back to all questions</button>
                )}
            </Box>

            {quizQuestions.length > 0 ? (

                <Box sx={{ mt: 3 }}>
                    <Typography variant="h5" gutterBottom>
                        Random {category} Quiz Preview
                    </Typography>
                    <Grid container spacing={3} direction="column">
                        {quizQuestions.map((q) => (
                            <Grid item xs={12} key={q.id}>{questionCard(q, false)}</Grid>
                        ))}
                    </Grid>
                </Box>

            ) : loading && !page ? (
                <Box sx={{ textAlign: "center", mt: 4 }}><CircularProgress /></Box>
            ) : page && page.content.length === 0 ? (
                <Typography color="text.secondary" sx={{ mt: 3 }}>No questions found.</Typography>
            ) : page && (
                <>
                    <Grid container spacing={3} direction="column" sx={{ opacity: loading ? 0.5 : 1 }}>
                        {page.content.map((q) => (
                            <Grid item xs={12} key={q.id}>{questionCard(q, true)}</Grid>
                        ))}
                    </Grid>
                    <Pager page={page} onChange={setPageNo} label="questions" />
                </>
            )}

        </Container>

    );
}

export default Question;
