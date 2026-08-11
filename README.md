# 🎬 Cinema Matrix — Movie Ticket Booking System

A desktop movie ticket booking application built with **JavaFX**, featuring a dark, cinematic UI, real-time seat selection, and an admin-style control console for managing movies, bookings, and revenue.

## Features

- **Login Console** — Simple authenticated entry screen (admin / 1234)
- **Movie Catalog** — Browse movies in a responsive card grid with poster, genre, and rating
- **Seat Selection** — Interactive seat map with live seat availability and total price calculation
- **Payment Checkout** — Choose payment method and confirm booking
- **Booking History** — View and cancel past bookings
- **Undo Last Booking** — One-click undo for the most recent transaction
- **Trending Movies** — Ranks movies by total revenue using a max-heap (priority queue)
- **Search & Filter** — Search by title, filter by genre, sort by price/rating
- **Add New Movies** — Add movies to the catalog with custom poster (URL or local file)
- **Live Dashboard Metrics** — Total revenue, active movies, and total bookings at a glance

## Tech & Data Structures

- **Language:** Java
- **UI Framework:** JavaFX
- **Data Structures used:**
  - Custom Linked List — stores and manages the movie catalog
  - Queue — logs ticket bookings in order
  - Stack — powers the "Undo Last Booking" feature
  - Priority Queue (Max-Heap) — ranks trending/top-revenue movies
  - HashSet — tracks selected seats during booking

## Project Structure

```
src/
 └── APP/
      └── CinemaMatrix.java   # Main application class
```

## How to Run

1. Clone the repository:
   ```
   git clone https://github.com/umerhafsa30-lang/cinema-matrix.git
   ```
2. Open the project in Eclipse (or any IDE with JavaFX support).
3. Make sure the JavaFX SDK is set up in your build path.
4. Run `CinemaMatrix.java`.
5. Log in with:
   - **Username:** admin
   - **Password:** 1234

## Screenshots

![Login Screen](screenshots/login.png)
![Dashboard](screenshots/dashboard.png)
![Seat Selection](screenshots/seat%20selection.png)
![Add Movie](screenshots/Add%20catalog%20movie.png)

## Author

Developed by [Hafsa](https://github.com/umerhafsa30-lang)
