import { Alert } from 'react-bootstrap';

interface Props {
  message: string;
}

export function ErrorAlert({ message }: Props) {
  return <Alert variant="danger">{message}</Alert>;
}
