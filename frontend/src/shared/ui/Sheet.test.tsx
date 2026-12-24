import { fireEvent, render, screen } from '@testing-library/react';
import { expect, it, vi } from 'vitest';
import { Sheet } from './Sheet';

function open() {
  const onClose = vi.fn();
  render(
    <Sheet title="Buy" onClose={onClose}>
      <input aria-label="Shares" />
    </Sheet>,
  );
  return { onClose, dialog: screen.getByRole('dialog'), field: screen.getByLabelText('Shares') };
}

it('closes with a click outside', () => {
  const { onClose, dialog } = open();
  fireEvent.pointerDown(dialog);
  fireEvent.click(dialog);
  expect(onClose).toHaveBeenCalledOnce();
});

it('stays open when text is selected with the mouse and the button is released outside', () => {
  const { onClose, dialog, field } = open();
  fireEvent.pointerDown(field);
  // The browser sends the click to the element that contains both ends of the movement.
  fireEvent.click(dialog);
  expect(onClose).not.toHaveBeenCalled();
});
