export default function Home() {
  return (
    <main className="page-shell">
      <nav className="nav">
        <a className="brand" href="/">HONEST MIRROR</a>
        <div className="nav-links"><a href="/create">Create a page</a><a href="/privacy">Privacy</a></div>
      </nav>
      <section className="hero">
        <div className="eyebrow">A New Year reflection • 2027</div>
        <h1>Your friends know things about you that <em>you may not know.</em></h1>
        <p>Ask your friends to be honest. Find out what they really think about you.</p>
        <a className="primary" href="/create">Create your page <span>→</span></a>
        <small>One time ₹99 to see all friends&apos; answers • No subscriptions</small>
      </section>
      <section className="steps">
        <article><b>01</b><h2>Create your page</h2><p>Choose questions and name your page.</p></article>
        <article><b>02</b><h2>Share it</h2><p>Send the link to friends you trust.</p></article>
        <article><b>03</b><h2>Read honest answers</h2><p>See what friends think about you.</p></article>
      </section>
    </main>
  );
}
