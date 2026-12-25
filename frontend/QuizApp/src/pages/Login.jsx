import React, { useState , useContext } from "react";
import { Container, Card, CardContent, Typography, Box } from "@mui/material";
import { notify } from "../utils/Toast";
import Input from "../components/Input";
import Button from "../components/Button";
import { generateToken } from "../services/AuthApi";
import { apiErrorMessage } from "../services/QuizApi";
import { useNavigate } from "react-router-dom";
import { AuthContext } from "../context/AuthContext";


function Login() {

    const [username, setUsername] = useState("");
    const [password, setPassword] = useState("");
    const navigate = useNavigate();
    const { login } = useContext(AuthContext);


    const handleLogin = async (e) => {
        e.preventDefault();
        try {
            const payload = { username, password };
            const data = await generateToken(payload);
           // localStorage.setItem("token", data);
            login(data);
            navigate("/");
            notify.success("User Logged in Successfully");
        } catch (error) {
            const status = error.response?.status;
            if (status === 401 || status === 403 || status === 404) {
                // the server deliberately does not say whether the username or the password was wrong
                notify.error("Invalid username or password");
            }
            else if (status === 503) {
                // ApiClient already shows the "service unavailable" toast
            }
            else {
                notify.error(apiErrorMessage(error, "Login failed"));
            }
        }

    };

    return (

        <Container maxWidth="sm">

            <Card
                elevation={6}
                sx={{
                    mt: 10,
                    borderRadius: 3,
                    backgroundColor: "#f9fafb"
                }}
            >

                <CardContent>

                    <Typography
                        variant="h5"
                        fontWeight="bold"
                        textAlign="center"
                        sx={{ mb: 4 }}
                    >
                        Login
                    </Typography>

                    <form onSubmit={handleLogin}>

                        <Box
                            sx={{
                                display: "flex",
                                flexDirection: "column",
                                alignItems: "center"
                            }}
                        >

                            <Input
                                caption="Username"
                                value={username}
                                onChange={(e) => setUsername(e.target.value)}
                                required
                                width={300}
                                height={40}
                            />

                            <Input
                                type="password"
                                caption="Password"
                                value={password}
                                onChange={(e) => setPassword(e.target.value)}
                                required
                            />

                        </Box>

                        <Box
                            sx={{
                                display: "flex",
                                justifyContent: "center",
                                mt: 2
                            }}
                        >

                            <Button
                                caption="Login"
                                type="submit"
                                variant="contained"
                                width={150}
                                height={40}
                            />

                        </Box>

                    </form>

                    <Typography
                        variant="body2"
                        textAlign="center"
                        sx={{ mt: 2, cursor: "pointer", color: "blue" }}
                        onClick={() => navigate("/signup")}
                    >
                        Dodn't have account? Signup
                    </Typography>

                </CardContent>

            </Card>

        </Container>
    );
}

export default Login;