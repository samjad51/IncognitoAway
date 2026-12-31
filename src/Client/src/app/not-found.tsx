import { ButtonLink, PageHeader } from "@/components/ui";

export default function NotFound() {
  return (
    <div className="pb-28 text-center">
      <PageHeader title="This page isn’t here.">The link may be old, or the address may be mistyped.</PageHeader>
      <ButtonLink href="/">Go to the home page</ButtonLink>
    </div>
  );
}
