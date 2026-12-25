import React, { useContext } from "react";
import { useNavigate } from "react-router-dom";
import { AuthContext } from "../context/AuthContext";
import { isAdmin } from "../utils/roles";

function Home() {

  const navigate = useNavigate();
  const { user } = useContext(AuthContext);

  return (

    <div style={{ textAlign: "center", marginTop: "80px" }}>

      <h1>Welcome to Quiz Application</h1>

      <p>Create Questions and Play Quiz</p>

      <div style={{ marginTop: "30px" }}>

        <button
          style={btn}
          onClick={() => navigate("/questions")}
        >
          View Questions
        </button>

        <button
          style={btn}
          onClick={() => navigate("/quiz")}
        >
          Play a Quiz
        </button>

        <button
          style={btn}
          onClick={() => navigate("/leaderboard")}
        >
          Leaderboard
        </button>

        {isAdmin(user) && (
          <button
            style={btn}
            onClick={() => navigate("/add-question")}
          >
            Add Question
          </button>
        )}

      </div>

    </div>
  );
}

const btn = {
  padding: "15px 30px",
  margin: "10px",
  fontSize: "16px",
  cursor: "pointer"
};

export default Home;