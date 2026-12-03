# AI StudySprint

An AI-powered study planner designed to help college students prepare for their examinations through personalized study schedules, recommended learning activities, and practice questions.

## Project Overview

AI StudySprint uses Gemini AI to generate personalized study plans based on the student's subject, exam date, topics to review, available study hours, and perceived difficulty level.

## Features

- **Personalized Study Plans** – Generates study schedules based on student inputs.
- **AI Study Recommendations** – Provides suggested learning activities and study techniques.
- **Practice Questions** – Generates five practice questions with answers and explanations.
- **Study Plan History** – Saves generated study plans locally using Room Database.
- **Saved Plan Management** – Allows users to view and delete previously generated plans.

## Technologies Used

- Kotlin
- Jetpack Compose
- Material 3
- Gemini AI API
- Room Database
- Android Studio
- Gradle

## AI Integration

The application uses the Gemini API through the `generateContent` endpoint. AI-generated responses are requested in JSON format and processed by the application to display study schedules, recommended activities, and practice questions.

## Local Setup

1. Clone this repository.
2. Open the project in Android Studio.
3. Add your Gemini API key to your local `local.properties` file:

   `GEMINI_API_KEY=YOUR_API_KEY`

4. Keep your API key private. Never upload `local.properties` or expose API keys in public repositories.
5. Sync Gradle and build the application.

## Project Type

Native Android Application

## Purpose

Developed as an ITMSD 1 Final Project to demonstrate Android application development and AI integration for educational purposes.
