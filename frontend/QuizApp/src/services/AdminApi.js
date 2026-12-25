import ApiClient from "./ApiClient";

// { content: [{ id, username, role }], page, size, totalElements, totalPages, adminCount }
export const listUsers = async ({ search = "", page = 0, size = 10 } = {}) => {
  const response = await ApiClient.get("/auth/admin/users", { params: { search, page, size } });
  return response.data;
};

// role: "ROLE_ADMIN" | "ROLE_USER" (applies from the user's next login)
export const changeUserRole = async (username, role) => {
  const response = await ApiClient.put(`/auth/admin/users/${encodeURIComponent(username)}/role`, { role });
  return response.data;
};

export const createAdmin = async ({ username, password }) => {
  const response = await ApiClient.post("/auth/admin/create", { username, password });
  return response.data;
};
