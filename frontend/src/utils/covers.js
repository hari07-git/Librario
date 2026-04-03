const LOCAL_PLACEHOLDER = "/images/book-placeholder.jpg";

function normalizeIsbn(isbn) {
  if (!isbn) return "";
  return String(isbn).replace(/[^0-9Xx]/g, "").toUpperCase();
}

export function getBookCoverUrl(book) {
  if (!book) return LOCAL_PLACEHOLDER;
  if (book.coverImageUrl) return book.coverImageUrl;

  const isbn = normalizeIsbn(book.isbn);
  if (isbn) {
    // Uses Open Library covers. If the image is missing, the <img> onError handler will fallback.
    return `https://covers.openlibrary.org/b/isbn/${encodeURIComponent(isbn)}-L.jpg`;
  }

  return LOCAL_PLACEHOLDER;
}

export function getCoverPlaceholderUrl() {
  return LOCAL_PLACEHOLDER;
}

