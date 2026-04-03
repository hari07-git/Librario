import { Navigate, Route, Routes } from "react-router-dom";
import Layout from "./components/Layout";
import ProtectedRoute from "./components/ProtectedRoute";
import DashboardPage from "./pages/DashboardPage";
import LandingPage from "./pages/LandingPage";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import BooksPage from "./pages/BooksPage";
import MembersPage from "./pages/MembersPage";
import PlansPage from "./pages/PlansPage";
import BorrowPage from "./pages/BorrowPage";
import PasswordResetPage from "./pages/PasswordResetPage";
import PasswordChangePage from "./pages/PasswordChangePage";
import ProfilePage from "./pages/ProfilePage";
import CreateLibrarianPage from "./pages/CreateLibrarianPage";
import MemberMembershipPage from "./pages/MemberMembershipPage";
import MyBooksPage from "./pages/MyBooksPage";
import OverdueBooksPage from "./pages/OverdueBooksPage";
import AddBookPage from "./pages/AddBookPage";
import AddMemberPage from "./pages/AddMemberPage";
import NotificationsPage from "./pages/NotificationsPage";
import PaymentsPage from "./pages/PaymentsPage";
import ReportsPage from "./pages/ReportsPage";
import ReservationsPage from "./pages/ReservationsPage";
import ApprovalsPage from "./pages/ApprovalsPage";

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/password-reset" element={<PasswordResetPage />} />
      <Route
        path="/app/*"
        element={
          <ProtectedRoute>
            <Layout>
              <Routes>
                <Route index element={<DashboardPage />} />
                <Route path="books" element={<BooksPage />} />
                <Route
                  path="books/new"
                  element={
                    <ProtectedRoute roles={["ROLE_ADMIN", "ROLE_LIBRARIAN"]}>
                      <AddBookPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="my-books"
                  element={
                    <ProtectedRoute roles={["ROLE_MEMBER"]}>
                      <MyBooksPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="membership"
                  element={
                    <ProtectedRoute roles={["ROLE_MEMBER"]}>
                      <MemberMembershipPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="overdues"
                  element={
                    <ProtectedRoute roles={["ROLE_MEMBER"]}>
                      <OverdueBooksPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="members"
                  element={
                    <ProtectedRoute roles={["ROLE_ADMIN", "ROLE_LIBRARIAN"]}>
                      <MembersPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="members/new"
                  element={
                    <ProtectedRoute roles={["ROLE_ADMIN", "ROLE_LIBRARIAN"]}>
                      <AddMemberPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="plans"
                  element={
                    <ProtectedRoute roles={["ROLE_ADMIN"]}>
                      <PlansPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="borrow"
                  element={
                    <ProtectedRoute roles={["ROLE_ADMIN", "ROLE_LIBRARIAN"]}>
                      <BorrowPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="reports"
                  element={
                    <ProtectedRoute roles={["ROLE_ADMIN", "ROLE_LIBRARIAN"]}>
                      <ReportsPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="reservations"
                  element={
                    <ProtectedRoute roles={["ROLE_ADMIN", "ROLE_LIBRARIAN", "ROLE_MEMBER"]}>
                      <ReservationsPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="librarians/new"
                  element={
                    <ProtectedRoute roles={["ROLE_ADMIN"]}>
                      <CreateLibrarianPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="approvals"
                  element={
                    <ProtectedRoute roles={["ROLE_ADMIN"]}>
                      <ApprovalsPage />
                    </ProtectedRoute>
                  }
                />
                <Route path="profile" element={<ProfilePage />} />
                <Route path="notifications" element={<NotificationsPage />} />
                <Route path="payments" element={<PaymentsPage />} />
                <Route path="password-change" element={<PasswordChangePage />} />
              </Routes>
            </Layout>
          </ProtectedRoute>
        }
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
