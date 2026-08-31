const express = require("express");
const mongoose = require("mongoose");
const cors = require("cors");
const bcrypt = require("bcrypt");
const path = require("path");
require("dotenv").config();

const app = express();

// middleware
app.use(cors());
app.use(express.json());

// Serve static frontend files from the parent directory
const staticPath = path.join(__dirname, "..");
console.log("Serving static files from:", staticPath);
app.use(express.static(staticPath));

// Serve index.html for root path
app.get("/", (req, res) => {
  const indexPath = path.join(__dirname, "..", "index.html");
  console.log("Attempting to serve:", indexPath);
  res.sendFile(indexPath);
});

const User = require("./models/User");

// database connection
mongoose.connect(process.env.MONGO_URI)
.then(()=>{
    console.log("MongoDB Connected");
})
.catch((error)=>{
    console.log("MongoDB Connection Error:", error);
});

// routes
app.use("/api/auth", require("./routes/auth"));

// server
app.listen(5000, ()=>{
    console.log("Server running on port 5000");
});