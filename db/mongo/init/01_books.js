//runs once, on the container's first start 
//owned by the Book Service flask).

db = db.getSiblingDB("bookstore_books");

//least-privilege account for the book service
db.createUser({
  user: process.env.BOOK_DB_USER,
  pwd: process.env.BOOK_DB_PASSWORD,
  roles: [{ role: "readWrite", db: "bookstore_books" }],
});

//the validator rejects malformed books at the database
db.createCollection("books", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["title", "author", "price", "stock"],
      properties: {
        title:  { bsonType: "string", minLength: 1 },
        author: { bsonType: "string", minLength: 1 },
        isbn:   { bsonType: "string" },
        genre:  { bsonType: "string" },
        year:   { bsonType: "int" },
        price:  { bsonType: "double", minimum: 0 },
        stock:  { bsonType: "int", minimum: 0 },   //number of available copies
      },
    },
  },
});
db.books.createIndex({ isbn: 1 }, { unique: true, sparse: true });

//seeding db, authors with multiple books
const seed = [
  // title, author, isbn, genre, year, price, stock
  ["1984", "George Orwell", "9780451524935", "Dystopian", 1949, 9.99, 25],
  ["Animal Farm", "George Orwell", "9780451526342", "Satire", 1945, 7.99, 30],
  ["Brave New World", "Aldous Huxley", "9780060850524", "Dystopian", 1932, 10.99, 18],
  ["Fahrenheit 451", "Ray Bradbury", "9781451673319", "Dystopian", 1953, 9.49, 20],
  ["The Hobbit", "J.R.R. Tolkien", "9780547928227", "Fantasy", 1937, 12.99, 22],
  ["The Fellowship of the Ring", "J.R.R. Tolkien", "9780547928210", "Fantasy", 1954, 14.99, 15],
  ["The Two Towers", "J.R.R. Tolkien", "9780547928203", "Fantasy", 1954, 14.99, 12],
  ["Pride and Prejudice", "Jane Austen", "9780141439518", "Romance", 1813, 6.99, 28],
  ["Emma", "Jane Austen", "9780141439587", "Romance", 1815, 7.49, 14],
  ["Sense and Sensibility", "Jane Austen", "9780141439662", "Romance", 1811, 7.49, 10],
  ["To Kill a Mockingbird", "Harper Lee", "9780061120084", "Classic", 1960, 11.99, 24],
  ["The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", "Classic", 1925, 10.49, 26],
  ["Moby-Dick", "Herman Melville", "9780142437247", "Adventure", 1851, 13.49, 8],
  ["Frankenstein", "Mary Shelley", "9780141439471", "Horror", 1818, 8.99, 16],
  ["Dracula", "Bram Stoker", "9780141439846", "Horror", 1897, 9.99, 13],
  ["The Catcher in the Rye", "J.D. Salinger", "9780316769488", "Classic", 1951, 9.99, 19],
  ["Crime and Punishment", "Fyodor Dostoevsky", "9780143058144", "Classic", 1866, 14.49, 9],
  ["The Brothers Karamazov", "Fyodor Dostoevsky", "9780374528379", "Classic", 1880, 17.99, 6],
  ["Dune", "Frank Herbert", "9780441172719", "Science Fiction", 1965, 10.99, 21],
  ["Foundation", "Isaac Asimov", "9780553293357", "Science Fiction", 1951, 8.99, 17],
  ["I, Robot", "Isaac Asimov", "9780553382563", "Science Fiction", 1950, 9.49, 11],
  ["The Old Man and the Sea", "Ernest Hemingway", "9780684801223", "Classic", 1952, 8.49, 20],
  ["Of Mice and Men", "John Steinbeck", "9780140177398", "Classic", 1937, 7.99, 23],
  ["The Grapes of Wrath", "John Steinbeck", "9780143039433", "Classic", 1939, 12.49, 10],
  ["Clean Code", "Robert C. Martin", "9780132350884", "Programming", 2008, 39.99, 7],
  ["Design Patterns", "Erich Gamma, Richard Helm, Ralph Johnson, John Vlissides", "9780201633610", "Programming", 1994, 49.99, 5],
  ["Database System Concepts", "Abraham Silberschatz, Henry F. Korth, S. Sudarshan", "9780078022159", "Computer Science", 2019, 89.99, 4],
];

db.books.insertMany(
  seed.map(([title, author, isbn, genre, year, price, stock]) => ({
    title,
    author,
    isbn,
    genre,
    year: NumberInt(year),
    price: Double(price),
    stock: NumberInt(stock),
  }))
);

print(`Seeded ${db.books.countDocuments()} books into bookstore_books.books`);
