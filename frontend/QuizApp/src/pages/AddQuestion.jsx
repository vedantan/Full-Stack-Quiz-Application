import React, { useEffect, useRef, useState } from "react";
import { addQuestion, getCategories } from "../services/QuestionApi";
import { apiErrorMessage } from "../services/QuizApi";
import { generateIdempotencyKey } from "../services/idempotency";
import { notify } from "../utils/Toast";
import Input from "../components/Input";

import {
  Box,
  Button,
  Card,
  CardContent,
  Typography,
  Grid,
  Container,
  Chip
} from "@mui/material";

function AddQuestion() {

  const [showForm, setShowForm] = useState(false);
  const [errors, setErrors] = useState({});
  const [question, setQuestion] = useState({
    questionTitle: "",
    option1: "",
    option2: "",
    option3: "",
    option4: "",
    rightAnswer: "",
    difficultylevel: "",
    category: ""
  });

  // existing categories, offered as one-click choices so the same category is not typed two ways
  const [categories, setCategories] = useState([]);
  useEffect(() => {
    getCategories().then(setCategories).catch(() => setCategories([]));
  }, []);

  const handleChange = (e) => {
    setQuestion({
      ...question,
      [e.target.name]: e.target.value
    });
  };

  // One key per "add question" action. Double clicks and retries reuse it, so the server
  // stores the question once. A fresh key is generated only after a successful save.
  const idempotencyKey = useRef(generateIdempotencyKey());

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      await addQuestion(question, idempotencyKey.current);
      idempotencyKey.current = generateIdempotencyKey();
      notify.success("Question added successfully");
      setErrors({});
      setShowForm(false);
    } catch (err) {
      const data = err.response?.data;
      const status = err.response?.status;
      if (status === 400 && data && typeof data === "object" && !data.message) {
        // validation errors: { fieldName: "message", ... } -> show under each field
        setErrors(data);
        notify.error("Please fix the highlighted fields");
      } else if (status === 403) {
        notify.error("Only admins can add questions");
      } else if (status !== 503) { // 503 toast is shown by ApiClient
        setErrors({});
        notify.error(apiErrorMessage(err, "Could not add the question"));
      }
    }
  };

  return (
    <Container maxWidth="md">

      <Box
        sx={{
          mt: 6,
          display: "flex",
          justifyContent: "center"
        }}
      >

        {!showForm && (
          <Button
            variant="contained"
            size="large"
            sx={{
              px: 5,
              py: 1.5,
              borderRadius: 2,
              fontWeight: 600
            }}
            onClick={() => setShowForm(true)}
          >
            Add Question
          </Button>
        )}

      </Box>

      {showForm && (

        <Card
          elevation={6}
          sx={{
            mt: 1,
            borderRadius: 3,
            backgroundColor:"#fff9ff",
          }}
        >
          <CardContent>

            <Typography
              variant="h5"
              fontWeight="bold"
              sx={{ mb: 3 }}
            >
              Add Question
            </Typography>

            <form onSubmit={handleSubmit}>

              <Input
                name="questionTitle"
                //placeholder="Question"
                caption="Question"
                value={question.questionTitle}
                onChange={handleChange}
                error={errors.questionTitle}
                width="100%"
              />

              <Grid container spacing={2}>

                <Grid item xs={12} md={6}>
                  <Input
                    name="option1"
                    caption="Option 1"
                    value={question.option1}
                    onChange={handleChange}
                    error={errors.option1}
                    width="100%"
                  />
                </Grid>

                <Grid item xs={12} md={6}>
                  <Input
                    name="option2"
                    caption="Option 2"
                    value={question.option2}
                    onChange={handleChange}
                    error={errors.option2}
                    width="100%"
                  />
                </Grid>

                <Grid item xs={12} md={6}>
                  <Input
                    name="option3"
                    caption="Option 3"
                    value={question.option3}
                    onChange={handleChange}
                    error={errors.option3}
                    required={true}
                    width="100%"
                  />
                </Grid>

                <Grid item xs={12} md={6}>
                  <Input
                    name="option4"
                    caption="Option 4"
                    value={question.option4}
                    onChange={handleChange}
                    error={errors.option4}
                    width="100%"
                  />
                </Grid>

              </Grid>

              <Grid container spacing={2} sx={{ mt: 1 }}>

                <Grid item xs={12} md={4}>
                  <Input
                    name="rightAnswer"
                    caption="Right Answer"
                    value={question.rightAnswer}
                    onChange={handleChange}
                    error={errors.rightAnswer}
                    width="100%"
                  />
                </Grid>

                <Grid item xs={12} md={4}>
                  <Input
                    name="difficultylevel"
                    caption="Difficulty Level"
                    value={question.difficultylevel}
                    onChange={handleChange}
                    error={errors.difficultylevel}
                    width="100%"
                  />
                </Grid>

                <Grid item xs={12} md={4}>
                  <Input
                    name="category"
                    caption="Category"
                    value={question.category}
                    onChange={handleChange}
                    error={errors.category}
                    width="100%"
                  />
                  {categories.length > 0 && (
                    <Box sx={{ mt: 1, display: "flex", flexWrap: "wrap", gap: 0.5 }}>
                      {categories.map((c) => (
                        <Chip
                          key={c}
                          label={c}
                          size="small"
                          color={question.category === c ? "primary" : "default"}
                          onClick={() => setQuestion({ ...question, category: c })}
                        />
                      ))}
                    </Box>
                  )}
                </Grid>

              </Grid>

              <Box
                sx={{
                  mt: 4,
                  display: "flex",
                  justifyContent: "flex-end",
                  gap: 2
                }}
              >

                <Button
                  variant="outlined"
                  color="secondary"
                  onClick={() => setShowForm(false)}
                >
                  Cancel
                </Button>

                <Button
                  variant="contained"
                  type="submit"
                  sx={{
                    px: 4,
                    fontWeight: 600
                  }}
                >
                  Submit
                </Button>

              </Box>

            </form>

          </CardContent>
        </Card>

      )}

    </Container>
  );
}

export default AddQuestion;