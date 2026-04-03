import { Link, NavLink, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { formatRoles } from "../utils/roles";

const librarianRoles = ["ROLE_ADMIN", "ROLE_LIBRARIAN"];

export default function Layout({ children }) {
  const { auth, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const hasLibrarianAccess = auth?.roles?.some((role) => librarianRoles.includes(role));
  const isAdmin = auth?.roles?.includes("ROLE_ADMIN");
  const isMember = auth?.roles?.includes("ROLE_MEMBER");
  const roleLabels = formatRoles(auth?.roles);
  const pageMeta = getPageMeta(location.pathname, isAdmin, isMember);

  function handleLogout() {
    logout();
    navigate("/");
  }

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand-block">
          <div className="brand-line">
            <Link to="/app" className="brand">Librario</Link>
            <span className="brand-badge">Library OS</span>
          </div>
          <p>{hasLibrarianAccess ? "Operations" : "Member Portal"}</p>
        </div>
        <nav>
          <NavLink to="/app">Dashboard</NavLink>
          <NavLink to="/app/books">Books</NavLink>
          {hasLibrarianAccess && <NavLink to="/app/books/new">Add Book</NavLink>}
          {isMember && <NavLink to="/app/my-books">My Books</NavLink>}
          {isMember && <NavLink to="/app/overdues">Overdue Books</NavLink>}
          {isMember && <NavLink to="/app/membership">Buy Membership</NavLink>}
          {hasLibrarianAccess && <NavLink to="/app/members">Membership</NavLink>}
          {hasLibrarianAccess && <NavLink to="/app/members/new">Add Member</NavLink>}
          {hasLibrarianAccess && <NavLink to="/app/borrow">Issue / Return</NavLink>}
          <NavLink to="/app/reservations">Reservations</NavLink>
          {hasLibrarianAccess && <NavLink to="/app/reports">Reports</NavLink>}
          {isAdmin && <NavLink to="/app/plans">Plans</NavLink>}
          {isAdmin && <NavLink to="/app/approvals">Approvals</NavLink>}
          {isAdmin && <NavLink to="/app/librarians/new">Create Librarian</NavLink>}
          <NavLink to="/app/notifications">Notifications</NavLink>
          <NavLink to="/app/payments">Payments</NavLink>
          <NavLink to="/app/profile">Profile</NavLink>
          <NavLink to="/app/password-change">Password</NavLink>
        </nav>
        <section className="sidebar-card">
          <span className="sidebar-label">Access</span>
          <strong>{hasLibrarianAccess ? "Operations Mode" : "Member Mode"}</strong>
          <p>{isAdmin ? "Administrative controls enabled." : isMember ? "Browse, buy membership, and borrow with approval." : "Role-based navigation active."}</p>
          <div className="role-badge-row">
            {roleLabels.map((role) => (
              <span key={role} className="role-chip">{role}</span>
            ))}
          </div>
        </section>
        <button className="ghost-button" onClick={handleLogout}>Logout</button>
      </aside>
      <main className="content">
        <header className="page-header">
          <div>
            <p className="eyebrow">{pageMeta.eyebrow}</p>
            <h1>{pageMeta.title}</h1>
            <p className="page-subtitle">{pageMeta.subtitle}</p>
          </div>
          <div className="profile-card compact-profile-card">
            <div className="profile-chip">
              <img
                src={auth?.avatarUrl || `https://api.dicebear.com/9.x/thumbs/svg?seed=${encodeURIComponent(auth?.fullName || "reader")}`}
                alt={auth?.fullName}
              />
              <div>
                <strong>{auth?.fullName}</strong>
                <span>{roleLabels.join(" · ")}</span>
              </div>
            </div>
          </div>
        </header>
        {children}
      </main>
    </div>
  );
}

function getPageMeta(pathname, isAdmin, isMember) {
  if (pathname.endsWith("/profile")) {
    return {
      eyebrow: "Account",
      title: "Profile",
      subtitle: "Update your identity, contact details, avatar, and account settings."
    };
  }
  if (pathname.endsWith("/books")) {
    return {
      eyebrow: "Catalog",
      title: "Books",
      subtitle: isMember
        ? "Browse the collection freely and request borrowing when you're ready."
        : "Manage titles, availability, and circulation access from one catalog view."
    };
  }
  if (pathname.endsWith("/books/new")) {
    return {
      eyebrow: "Catalog",
      title: "Add Book",
      subtitle: "Create a new catalog entry with metadata, categories, and stock."
    };
  }
  if (pathname.endsWith("/membership")) {
    return {
      eyebrow: "Membership",
      title: "Buy Membership",
      subtitle: "Choose a plan, complete payment, and wait for admin approval."
    };
  }
  if (pathname.endsWith("/overdues")) {
    return {
      eyebrow: "Fines",
      title: "Overdue Books",
      subtitle: "Review overdue borrowings and clear fines using the demo payment flow."
    };
  }
  if (pathname.endsWith("/members/new")) {
    return {
      eyebrow: "Membership",
      title: "Add Member",
      subtitle: "Create a member directly and assign their membership plan."
    };
  }
  if (pathname.endsWith("/members")) {
    return {
      eyebrow: "Membership",
      title: "Members",
      subtitle: "Manage members, approvals, and paid membership requests."
    };
  }
  if (pathname.endsWith("/borrow")) {
    return {
      eyebrow: "Circulation",
      title: "Issue And Return",
      subtitle: "Approve requests, issue books, process returns, and track active loans."
    };
  }
  if (pathname.endsWith("/reservations")) {
    return {
      eyebrow: "Reservations",
      title: "Reservations",
      subtitle: "Place holds on unavailable books and process reservation approvals."
    };
  }
  if (pathname.endsWith("/reports")) {
    return {
      eyebrow: "Reports",
      title: "Reports",
      subtitle: "Review library activity, top borrowed books, and fine totals."
    };
  }
  if (pathname.endsWith("/approvals")) {
    return {
      eyebrow: "Administration",
      title: "Approvals",
      subtitle: "Approve borrow requests, memberships, and reservations."
    };
  }
  if (pathname.endsWith("/password-change")) {
    return {
      eyebrow: "Security",
      title: "Password",
      subtitle: "Change your password and keep your account protected."
    };
  }
  if (pathname.endsWith("/notifications")) {
    return {
      eyebrow: "Notifications",
      title: "Notifications",
      subtitle: "Review reminders, approvals, low stock alerts, and system updates."
    };
  }
  if (pathname.endsWith("/payments")) {
    return {
      eyebrow: "Finance",
      title: "Payments",
      subtitle: "Review demo payment receipts for memberships and fines."
    };
  }
  return {
    eyebrow: "Library Management",
    title: isAdmin ? "Admin Dashboard" : isMember ? "Member Dashboard" : "Operations Dashboard",
    subtitle: isAdmin
      ? "Monitor memberships, approvals, books, and daily circulation."
      : isMember
        ? "Browse books, manage your account, and follow your membership journey."
        : "Track catalog health, memberships, and daily circulation."
  };
}
