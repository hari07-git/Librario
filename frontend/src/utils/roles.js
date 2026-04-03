export function formatRole(role) {
  switch (role) {
    case "ROLE_ADMIN":
      return "Admin";
    case "ROLE_LIBRARIAN":
      return "Librarian";
    case "ROLE_MEMBER":
      return "Member";
    default:
      return role?.replace(/^ROLE_/, "").replace(/_/g, " ") || "User";
  }
}

export function formatRoles(roles = []) {
  return roles.map(formatRole);
}
