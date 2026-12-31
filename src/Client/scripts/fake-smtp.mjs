// A fake mail server for development. It prints each email and never delivers anything.
import { simpleParser } from "mailparser";
import { SMTPServer } from "smtp-server";

const PORT = 1025;

const server = new SMTPServer({
  authOptional: true,
  disabledCommands: ["STARTTLS"],
  onData(stream, _session, done) {
    simpleParser(stream).then((mail) => {
      const to = [mail.to].flat().map((address) => address?.text).join(", ");
      console.log(`\n${"=".repeat(72)}\nTo:      ${to}\nFrom:    ${mail.from?.text}\nSubject: ${mail.subject}\n\n${mail.text}`);
      done();
    }, done);
  },
});

server.on("error", (error) => {
  console.error(error.message);
  process.exit(1);
});
server.listen(PORT, "localhost", () => console.log(`Fake mail server on localhost:${PORT}. Emails will be printed here.`));
