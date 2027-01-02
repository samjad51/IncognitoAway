import type { Metadata } from "next";
import { FaqList } from "@/components/Faq";
import { BlockScreen, HomeScreen, TabDemo } from "@/components/Phone";
import { Container, DownloadBand, MoreLink, PlayButton, Tile } from "@/components/ui";
import { pickFaq } from "@/content/faq";
import { BROWSERS } from "@/content/site";

export const metadata: Metadata = { alternates: { canonical: "/" } };

export default function Home() {
  return (
    <>
      <section className="overflow-hidden pt-16 text-center sm:pt-24">
        <Container>
          <h1 className="headline-xl">Block adult sites. Keep them blocked.</h1>
          <p className="lede mx-auto mt-6 max-w-2xl">
            Keep It Blocked filters the web in every app and browser on Android. It closes incognito tabs and blocks the apps you
            choose, too. For your child&rsquo;s phone, or your own.
          </p>
          <div className="mt-8 flex flex-wrap items-center justify-center gap-x-7 gap-y-2">
            <PlayButton />
            <MoreLink href="/features">See all features</MoreLink>
          </div>
        </Container>
        <div className="relative mt-14 h-[30rem] bg-[radial-gradient(ellipse_55%_50%_at_50%_50%,#6f2796_0%,#2c0f3d_50%,transparent_100%)] px-5 sm:mt-20 sm:h-[34rem]">
          <HomeScreen />
        </div>
      </section>

      <section className="relative bg-ink py-24 sm:py-32">
        <Container>
          <h2 className="headline-lg max-w-3xl">Start with the web. Then close the gaps.</h2>

          <div className="mt-12 grid gap-5 lg:grid-cols-5">
            <Tile className="grid items-center gap-10 md:grid-cols-2 md:gap-14 lg:col-span-5">
              <div>
                <h3 className="headline-md">Adult sites, blocked in every app and browser.</h3>
                <p className="mt-4 text-mist">
                  Turn on the web filter and adult sites stop loading, on Wi-Fi and mobile data. The recommended filter blocks
                  known scam and malware sites too.
                </p>
                <p className="mt-4 text-mist">
                  Then make it yours. Add any site you&rsquo;d rather not see, keep SafeSearch on, or hide pictures and videos on
                  Reddit and X.
                </p>
                <div className="mt-4"><MoreLink href="/features#web-filter">What the web filter can do</MoreLink></div>
              </div>
              <ul className="divide-y divide-line rounded-2xl bg-tile-2 px-5">
                {[
                  ["Adult websites", "Blocked"],
                  ["Scam and malware sites", "Blocked"],
                  ["reddit.com", "Blocked"],
                  ["Pictures and videos on X", "Hidden"],
                  ["SafeSearch", "On"],
                ].map(([name, state]) => (
                  <li key={name} className="flex justify-between gap-4 py-3.5">
                    <span>{name}</span>
                    <span className="text-lilac">{state}</span>
                  </li>
                ))}
              </ul>
            </Tile>

            <Tile className="lg:col-span-3">
              <h3 className="headline-md">Incognito tabs close themselves.</h3>
              <p className="mt-4 mb-8 text-mist">
                The web filter works in incognito too, but you can shut those tabs as soon as they open. All day or during the
                hours you set, in {BROWSERS.slice(0, 3).join(", ")} and more.
              </p>
              <TabDemo />
            </Tile>

            <Tile className="flex flex-col pb-0! lg:col-span-2">
              <h3 className="headline-md">Apps that don&rsquo;t open.</h3>
              <p className="mt-4 mb-8 text-mist">
                Choose TikTok, Instagram or anything else. A block screen takes its place.
              </p>
              <div className="mt-auto"><BlockScreen /></div>
            </Tile>
          </div>
        </Container>
      </section>

      <section className="bg-tile py-24 sm:py-32">
        <Container>
          <h2 className="headline-lg max-w-3xl">Set up for someone you love. Including you.</h2>
          <div className="mt-14 grid gap-12 md:grid-cols-2 md:gap-16">
            <div>
              <h3 className="headline-md">For your child</h3>
              <p className="mt-4 text-mist">
                Filter adult sites, keep SafeSearch on and block the apps they&rsquo;re not ready for. Then lock your settings
                behind a password, and get an alert on the phone if protection stops.
              </p>
              <p className="mt-4 text-mist">
                Activity keeps a record of videos, music and downloads from supported browsers. We recommend telling them
                it&rsquo;s there.
              </p>
            </div>
            <div>
              <h3 className="headline-md">For yourself</h3>
              <p className="mt-4 text-mist">
                Some decisions are easier to make ahead of time. Turn on the 3&#8209;day delay, and disabling protection takes an
                unlock code you created three days earlier.
              </p>
              <p className="mt-4 text-mist">
                By the time a code works, the moment has usually passed. You can also ask someone you trust to be your
                accountability partner, and make theirs the only codes that work.
              </p>
            </div>
          </div>
        </Container>
      </section>

      <section className="py-24 sm:py-32">
        <Container>
          <div className="rise rounded-tile bg-[linear-gradient(160deg,#5b2280,#2a0f3b_70%)] px-7 py-16 text-center sm:px-16 sm:py-24">
            <h2 className="headline-lg">Need it to stay put? Go Strict.</h2>
            <p className="lede mx-auto mt-5 max-w-2xl text-white/80!">
              Strict locks the adult filter in place, takes incognito out of Chrome and stops Keep It Blocked being uninstalled.
              It&rsquo;s set up once, from a computer.
            </p>
            <div className="mt-5"><MoreLink href="/strict-mode">Learn about Strict</MoreLink></div>
          </div>
        </Container>
      </section>

      <section className="pb-24 sm:pb-32">
        <Container className="grid gap-10 md:grid-cols-2 md:gap-16">
          <h2 className="headline-lg">Your activity stays yours.</h2>
          <div className="text-mist">
            <p>
              There&rsquo;s no account to create. The activity record is kept on the phone, where you can see it and delete it. If you choose to view it on the web too, it&rsquo;s encrypted with your app password first.
              Only notifications from supported browsers are checked.
            </p>
            <p className="mt-4">
              The web filter is optional. When it&rsquo;s on, website addresses are checked by the filter service you choose, which never sees
              the pages you view or what you type.
            </p>
            <div className="mt-2"><MoreLink href="/privacy">Read the privacy policy</MoreLink></div>
          </div>
        </Container>
      </section>

      <section>
        <Container>
          <h2 className="headline-lg mb-10">Questions, answered.</h2>
          <FaqList items={pickFaq("web-filter", "browsers", "tampering", "delay")} />
          <div className="mt-4"><MoreLink href="/faq">See every question</MoreLink></div>
        </Container>
      </section>

      <DownloadBand />
    </>
  );
}
