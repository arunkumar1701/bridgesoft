import { initializeApp } from "firebase/app";
import { getAuth } from "firebase/auth";

const firebaseConfig = {
  apiKey: "AIzaSyAZCHzTZPdCsGtTy7bKR4i2gZvBq97auP8",
  authDomain: "bridgesoft-new-20260526.firebaseapp.com",
  projectId: "bridgesoft-new-20260526",
  storageBucket: "bridgesoft-new-20260526.firebasestorage.app",
  messagingSenderId: "1077712788068",
  appId: "1:1077712788068:web:e2d1e0033d747936dd5d71"
};

// Initialize Firebase
const app = initializeApp(firebaseConfig);
export const auth = getAuth(app);
