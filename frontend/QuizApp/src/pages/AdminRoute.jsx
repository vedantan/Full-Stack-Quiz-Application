import { useContext } from "react";
import { Navigate } from "react-router-dom";
import { AuthContext } from "../context/AuthContext";
import { isAdmin } from "../utils/roles";



/** Logged-in admins only. Hiding the page is for convenience; the backend enforces the role. */
function AdminRoute({ children }) {
  const { token, user } = useContext(AuthContext);

  if (!token) {
    return <Navigate to="/login" />;
  }
  if (!isAdmin(user)) {
    return <Navigate to="/" />;
  }
  return children;
}

export default AdminRoute;
