db.createUser({
  user: "javaApiOwner",
  pwd: "password123!",
  roles: [{ role: "readWrite", db: "roommatesDB" }],
});
