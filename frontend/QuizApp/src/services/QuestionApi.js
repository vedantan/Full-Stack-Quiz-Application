import ApiClient from "./ApiClient"


// Paged question bank: { content, page, size, totalElements, totalPages }.
// rightAnswer is only filled in for admins.
export const getAllQuestions = (page = 0, size = 10) => {
    return ApiClient.get(`/questions/allQuestions`, { params: { page, size } });
}

export const getQuestionsByCategory = (category, page = 0, size = 10) => {
    return ApiClient.get(`/questions/category/${encodeURIComponent(category)}`, { params: { page, size } });
}

// Categories that have at least one question
export const getCategories = async () => {
    const response = await ApiClient.get("/questions/categories");
    return response.data;
}

// idempotencyKey (optional): pass the same key for every attempt of the same "add" action,
// so a double click or a retry can never create the question twice.
export const addQuestion = async  (question, idempotencyKey) => {
    const response = await ApiClient.post("/questions/addQuestion", question, {
        headers: idempotencyKey ? { "Idempotency-Key": idempotencyKey } : {}
    });
    return response.data;
};

export const generateQuestionListForQuiz = async (category, noOfQuestion) => {
    return await ApiClient.get("/questions/generate", {
        params: {
            category: category,
            noOfQues: noOfQuestion
        }
    });
};

export const getQuestionsFromIds = async (questionIds) => {
  return await ApiClient.post("/questions/getQuestions", questionIds);
};
