import ApiClient from "./ApiClient";

// All list endpoints return a page: { content, page (0-based), size, totalElements, totalPages }.

export const createQuiz = async (dto) => {
        const response = await ApiClient.post("/quiz/create" , dto);
        return response.data;
}


export const getQuiz = async (id) => {
    const response = await ApiClient.get(`/quiz/get/${id}` );
    return response.data;
}


export const getIds = () => {
  return ApiClient.get("/quiz/getAllId");
};

// page of [{ id, title, questionCount, category, createdAt }], newest first
export const getQuizList = async ({ category = "", page = 0, size = 10 } = {}) => {
  const response = await ApiClient.get("/quiz/all", {
    params: { page, size, ...(category ? { category } : {}) }
  });
  return response.data;
};

// categories that have at least one quiz
export const getQuizCategories = async () => {
  const response = await ApiClient.get("/quiz/categories");
  return response.data;
};

// answers: { [questionId]: "chosen option text" }
// returns { resultId, quizId, quizTitle, score, total, submittedAt, review: [...] }
// idempotencyKey: one key per attempt. Retries and double clicks send the same key,
// so the server saves the attempt once (and ApiClient may safely retry it).
export const submitQuiz = async (quizId, answers, idempotencyKey) => {
  const body = Object.entries(answers).map(([id, response]) => ({ id: Number(id), response }));
  const response = await ApiClient.post(`/quiz/submit/${quizId}`, body, {
    headers: idempotencyKey ? { "Idempotency-Key": idempotencyKey } : {}
  });
  return response.data;
};

// page of the logged-in user's attempts, newest first (without review)
export const getMyResults = async (page = 0, size = 10) => {
  const response = await ApiClient.get("/quiz/my-results", { params: { page, size } });
  return response.data;
};

// one attempt with its per-question review
export const getResultReview = async (resultId) => {
  const response = await ApiClient.get(`/quiz/results/${resultId}/review`);
  return response.data;
};

// { page: page of [{ rank, username, score, totalQuestions, attempts, quizzesPlayed }], me, quizId }
// quizId empty = overall leaderboard (best score per quiz, summed)
export const getLeaderBoard = async ({ quizId = "", page = 0, size = 10 } = {}) => {
  const response = await ApiClient.get("/quiz/leaderboard", {
    params: { page, size, ...(quizId ? { quizId } : {}) }
  });
  return response.data;
}

/** Readable message from an API error (server JSON message, plain text, or fallback). */
export const apiErrorMessage = (error, fallback = "Something went wrong") => {
  const data = error?.response?.data;
  if (typeof data === "string" && data.trim()) return data;
  if (data && typeof data === "object" && data.message) return data.message;
  return error?.message || fallback;
};
