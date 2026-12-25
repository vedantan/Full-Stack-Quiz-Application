import React, { useContext, useEffect, useState } from "react";
import {
  Container,
  Card,
  CardContent,
  Typography,
  Tabs,
  Tab,
  Box,
  Stack,
  TextField,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Chip,
  Button as MuiButton,
  CircularProgress,
  Alert,
} from "@mui/material";
import { useNavigate } from "react-router-dom";
import { AuthContext } from "../context/AuthContext";
import { listUsers, changeUserRole, createAdmin } from "../services/AdminApi";
import { apiErrorMessage } from "../services/QuizApi";
import { notify } from "../utils/Toast";
import { ADMIN_ROLE } from "../utils/roles";
import Pager from "../components/Pager";

const PAGE_SIZE = 10;

/** Admin panel: manage users and roles, create admins, shortcuts to content tools. */
function AdminPanel() {
  const [tab, setTab] = useState(0);

  return (
    <Container maxWidth="md" sx={{ mt: 5, mb: 5 }}>
      <Card elevation={6} sx={{ borderRadius: 3 }}>
        <CardContent>
          <Typography variant="h5" fontWeight={700} sx={{ mb: 2 }}>
            Admin Panel
          </Typography>
          <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 3 }}>
            <Tab label="Users" />
            <Tab label="Create Admin" />
            <Tab label="Content" />
          </Tabs>
          {tab === 0 && <UsersTab />}
          {tab === 1 && <CreateAdminTab onCreated={() => setTab(0)} />}
          {tab === 2 && <ContentTab />}
        </CardContent>
      </Card>
    </Container>
  );
}

function UsersTab() {
  const { user } = useContext(AuthContext);
  const me = user?.sub;

  const [search, setSearch] = useState("");
  const [query, setQuery] = useState(""); // applied search (debounced)
  const [pageNo, setPageNo] = useState(0);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(null); // username being changed
  const [reload, setReload] = useState(0);

  // apply the search 300ms after typing stops
  useEffect(() => {
    const t = setTimeout(() => { setQuery(search.trim()); setPageNo(0); }, 300);
    return () => clearTimeout(t);
  }, [search]);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    listUsers({ search: query, page: pageNo, size: PAGE_SIZE })
      .then((d) => { if (!cancelled) setData(d); })
      .catch((error) => { if (!cancelled) notify.error(apiErrorMessage(error, "Could not load users")); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [query, pageNo, reload]);

  const toggleRole = async (u) => {
    const newRole = u.role === ADMIN_ROLE ? "ROLE_USER" : ADMIN_ROLE;
    const verb = newRole === ADMIN_ROLE ? "Make" : "Remove admin rights from";
    if (!window.confirm(`${verb} ${u.username}${newRole === ADMIN_ROLE ? " an admin" : ""}?`)) return;
    setBusy(u.username);
    try {
      await changeUserRole(u.username, newRole);
      notify.success(`${u.username} is now ${newRole === ADMIN_ROLE ? "an admin" : "a user"} (from their next login)`);
      setReload((r) => r + 1);
    } catch (error) {
      notify.error(apiErrorMessage(error, "Could not change the role"));
    } finally {
      setBusy(null);
    }
  };

  return (
    <>
      <Stack direction="row" spacing={2} alignItems="center" sx={{ mb: 2 }}>
        <TextField
          size="small"
          label="Search username"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          sx={{ flex: 1 }}
        />
        {data && (
          <Typography variant="body2" color="text.secondary">
            {data.adminCount} {data.adminCount === 1 ? "admin" : "admins"}
          </Typography>
        )}
      </Stack>

      <Alert severity="info" sx={{ mb: 2 }}>
        Role changes take effect the next time the user logs in.
      </Alert>

      {loading && !data ? (
        <Box sx={{ textAlign: "center" }}><CircularProgress /></Box>
      ) : !data || data.content.length === 0 ? (
        <Typography color="text.secondary">No users found.</Typography>
      ) : (
        <Table size="small" sx={{ opacity: loading ? 0.5 : 1 }}>
          <TableHead>
            <TableRow>
              <TableCell>Username</TableCell>
              <TableCell>Role</TableCell>
              <TableCell align="right">Action</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {data.content.map((u) => {
              const isAdminUser = u.role === ADMIN_ROLE;
              const isMe = u.username === me;
              const lastAdmin = isAdminUser && data.adminCount <= 1;
              return (
                <TableRow key={u.id ?? u.username}>
                  <TableCell>{u.username}{isMe ? " (you)" : ""}</TableCell>
                  <TableCell>
                    <Chip
                      size="small"
                      label={isAdminUser ? "Admin" : "User"}
                      color={isAdminUser ? "secondary" : "default"}
                    />
                  </TableCell>
                  <TableCell align="right">
                    <MuiButton
                      size="small"
                      variant="outlined"
                      color={isAdminUser ? "error" : "primary"}
                      disabled={isMe || lastAdmin || busy === u.username}
                      title={isMe ? "You cannot change your own role" : lastAdmin ? "The last admin cannot be demoted" : ""}
                      onClick={() => toggleRole(u)}
                    >
                      {isAdminUser ? "Make user" : "Make admin"}
                    </MuiButton>
                  </TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      )}
      <Pager page={data} onChange={setPageNo} label="users" />
    </>
  );
}

function CreateAdminTab({ onCreated }) {
  const [form, setForm] = useState({ username: "", password: "", confirm: "" });
  const [saving, setSaving] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    if (form.password.length < 8) {
      notify.warning("Admin password must be at least 8 characters");
      return;
    }
    if (form.password !== form.confirm) {
      notify.warning("Passwords do not match");
      return;
    }
    setSaving(true);
    try {
      await createAdmin({ username: form.username.trim(), password: form.password });
      notify.success(`Admin ${form.username.trim()} created`);
      setForm({ username: "", password: "", confirm: "" });
      onCreated();
    } catch (error) {
      notify.error(apiErrorMessage(error, "Could not create admin"));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Box component="form" onSubmit={submit} sx={{ maxWidth: 380 }}>
      <Stack spacing={2}>
        <TextField
          label="Username"
          size="small"
          required
          value={form.username}
          onChange={(e) => setForm({ ...form, username: e.target.value })}
        />
        <TextField
          label="Password (min 8 characters)"
          type="password"
          size="small"
          required
          autoComplete="new-password"
          value={form.password}
          onChange={(e) => setForm({ ...form, password: e.target.value })}
        />
        <TextField
          label="Confirm password"
          type="password"
          size="small"
          required
          autoComplete="new-password"
          value={form.confirm}
          onChange={(e) => setForm({ ...form, confirm: e.target.value })}
        />
        <MuiButton type="submit" variant="contained" disabled={saving}>
          {saving ? "Creating..." : "Create Admin"}
        </MuiButton>
        <Typography variant="body2" color="text.secondary">
          To promote an existing user instead, use "Make admin" on the Users tab.
        </Typography>
      </Stack>
    </Box>
  );
}

function ContentTab() {
  const navigate = useNavigate();
  return (
    <Stack direction="row" spacing={2} flexWrap="wrap" useFlexGap>
      <MuiButton variant="contained" onClick={() => navigate("/add-question")}>Add Question</MuiButton>
      <MuiButton variant="contained" onClick={() => navigate("/quiz")}>Create Quiz</MuiButton>
      <MuiButton variant="outlined" onClick={() => navigate("/questions")}>Question Bank (with answers)</MuiButton>
      <MuiButton variant="outlined" onClick={() => navigate("/leaderboard")}>Leaderboard</MuiButton>
    </Stack>
  );
}

export default AdminPanel;
