import { Component, type ReactNode } from 'react';
import { Button } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Empty } from '@/shared/ui/States';

type Props = { address: string; children: ReactNode };

/** If a page cannot be downloaded or drawn, this says so in its place. Without it, React would leave the window empty. */
export class PageErrors extends Component<Props, { failed: boolean }> {
  override state = { failed: false };

  static getDerivedStateFromError() {
    return { failed: true };
  }

  override componentDidUpdate(before: Props) {
    if (this.state.failed && before.address !== this.props.address) this.setState({ failed: false });
  }

  override render() {
    if (!this.state.failed) return this.props.children;
    return (
      <Card>
        <Empty
          title="This page could not be opened"
          action={<Button onClick={() => window.location.reload()}>Try again</Button>}
        >
          Your data is safe. Check that the application is still running.
        </Empty>
      </Card>
    );
  }
}
