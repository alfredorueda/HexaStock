import { ButtonLink } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Empty } from '@/shared/ui/States';

export function NotFound() {
  return (
    <Card>
      <Empty title="This page does not exist" action={<ButtonLink to="/">Go to your portfolios</ButtonLink>}>
        The address may have changed, or it was copied with a letter missing.
      </Empty>
    </Card>
  );
}
