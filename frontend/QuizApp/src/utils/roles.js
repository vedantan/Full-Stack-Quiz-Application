export const ADMIN_ROLE = "ROLE_ADMIN";

/** True if the decoded JWT user is an admin. UI convenience only; the backend enforces roles. */
export const isAdmin = (user) => user?.role === ADMIN_ROLE;
