import React, { useEffect, useState } from 'react';

export default function App() {
  const [message, setMessage] = useState<string>('Loading...');

  useEffect(() => {
    fetch('/greet')
      .then((res) => res.json())
      .then((data) => setMessage(data.message ?? JSON.stringify(data)))
      .catch(() => setMessage('Could not reach backend'));
  }, []);

  return (
    <div className="container">
      <header className="hero">
        <h1>DineCore</h1>
        <p className="lead">Restaurant Orders System — initial welcome screen</p>
      </header>

      <main className="card">
        <h2>Welcome</h2>
        <p>Backend message: <strong>{message}</strong></p>
        <p>This frontend is built with React + TypeScript + Vite.</p>
        <div className="buttons">
          <a href="/greet" target="_blank" rel="noreferrer">Open /greet in new tab</a>
        </div>
      </main>

      <footer className="footer">© DineCore</footer>
    </div>
  );
}

